<!-- Task: S2-09 | Sang -->

<script setup>
import {
  ref,
  reactive,
  onMounted,
  watch,
  onBeforeUnmount
} from 'vue'

import { catalogApi, errorText } from '../services/api'

// ==================== STATE ====================

const categories = ref([])

const results = ref({
  content: [],
  totalElements: 0,
  totalPages: 0,
  number: 0
})

const loading = ref(false)
const error = ref('')

// ==================== FILTER ====================

const filter = reactive({
  q: '',
  categoryId: '',
  minPrice: '',
  maxPrice: '',
  sort: 'newest',
  page: 0,
  size: 12
})

let timer
let controller

// ==================== FETCH PRODUCTS ====================

async function fetchItems() {
  controller?.abort()
  controller = new AbortController()

  const current = controller

  loading.value = true
  error.value = ''

  try {
    const params = {
      ...filter,
      categoryId: filter.categoryId || undefined,
      minPrice: filter.minPrice || undefined,
      maxPrice: filter.maxPrice || undefined
    }

    const response = await catalogApi.products(
      params,
      current.signal
    )

    if (!current.signal.aborted) {
      results.value = response
    }

  } catch (e) {
    if (e.code !== 'ERR_CANCELED') {
      error.value = errorText(e)
    }

  } finally {
    if (controller === current) {
      loading.value = false
    }
  }
}

// ==================== ON MOUNTED ====================

onMounted(async () => {
  try {
    categories.value = await catalogApi.categories()
  } catch (e) {
    error.value = errorText(e)
  }

  fetchItems()
})

// ==================== WATCH FILTER ====================

watch(
  () => [
    filter.q,
    filter.categoryId,
    filter.minPrice,
    filter.maxPrice,
    filter.sort
  ],
  () => {
    filter.page = 0

    clearTimeout(timer)

    timer = setTimeout(fetchItems, 300)
  }
)

// ==================== CLEANUP ====================

onBeforeUnmount(() => {
  clearTimeout(timer)
  controller?.abort()
})

// ==================== PAGINATION ====================

function go(page) {
  filter.page = page
  fetchItems()
}

// ==================== FORMAT MONEY ====================

function money(n) {
  return n == null
    ? 'Liên hệ'
    : new Intl.NumberFormat('vi-VN', {
        style: 'currency',
        currency: 'VND'
      }).format(n)
}
</script>

<template>

  <!-- ==================== HERO SECTION ==================== -->

  <section class="hero">

    <span class="eyebrow">
      CYBERPHONE COLLECTION
    </span>

    <h1>
      Chọn chiếc iPhone<br>
      đúng với bạn.
    </h1>

    <p>
      Khám phá sản phẩm theo phiên bản, màu sắc và bộ nhớ.
      Dữ liệu lấy trực tiếp từ hệ thống.
    </p>

  </section>

  <!-- ==================== MAIN LAYOUT ==================== -->

  <div class="layout">

    <!-- ==================== FILTER SIDEBAR ==================== -->

    <aside class="filters">

      <h3>Bộ lọc</h3>

      <!-- SEARCH -->

      <label>
        Tìm iPhone

        <input
          v-model="filter.q"
          placeholder="Ví dụ: iPhone 16"
        />
      </label>

      <!-- CATEGORY -->

      <label>
        Danh mục

        <select v-model="filter.categoryId">

          <option value="">
            Tất cả
          </option>

          <option
            v-for="c in categories"
            :key="c.id"
            :value="c.id"
          >
            {{ c.name }}
          </option>

        </select>
      </label>

      <!-- MIN PRICE -->

      <label>
        Giá từ (VNĐ)

        <input
          v-model.number="filter.minPrice"
          type="number"
          min="0"
          placeholder="0"
        />
      </label>

      <!-- MAX PRICE -->

      <label>
        Đến (VNĐ)

        <input
          v-model.number="filter.maxPrice"
          type="number"
          min="0"
          placeholder="Không giới hạn"
        />
      </label>

      <!-- SORT -->

      <label>
        Sắp xếp

        <select v-model="filter.sort">

          <option value="newest">
            Mới cập nhật
          </option>

          <option value="nameAsc">
            Tên A–Z
          </option>

          <option value="nameDesc">
            Tên Z–A
          </option>

          <option value="priceAsc">
            Giá tăng dần
          </option>

          <option value="priceDesc">
            Giá giảm dần
          </option>

        </select>
      </label>

    </aside>

    <!-- ==================== PRODUCT RESULTS ==================== -->

    <section class="results">

      <!-- RESULTS HEADER -->

      <div class="results-head">

        <div>

          <span class="eyebrow">
            DANH SÁCH SẢN PHẨM
          </span>

          <h2>iPhone hiện có</h2>

        </div>

        <span class="muted">
          {{ results.totalElements }} sản phẩm
        </span>

      </div>

      <!-- ==================== ERROR MESSAGE ==================== -->

      <p
        v-if="error"
        role="alert"
        class="alert"
      >
        {{ error }}

        <button @click="fetchItems">
          Thử lại
        </button>
      </p>

      <!-- ==================== LOADING ==================== -->

      <p
        v-else-if="loading"
        class="notice"
      >
        Đang tải sản phẩm...
      </p>

      <!-- ==================== EMPTY RESULTS ==================== -->

      <p
        v-else-if="!results.content.length"
        class="notice"
      >
        Không có sản phẩm phù hợp.
        Hãy thử bộ lọc khác.
      </p>

      <!-- ==================== PRODUCT GRID ==================== -->

      <div
        v-else
        class="products"
      >

        <RouterLink
          v-for="p in results.content"
          :key="p.id"
          :to="'/products/' + p.id"
          class="product-card"
        >

          <!-- PRODUCT IMAGE -->

          <div class="product-photo">

            <img
              v-if="p.imageUrl"
              :src="p.imageUrl"
              :alt="p.name"
              loading="lazy"
            />

            <span v-else>
              iPhone
            </span>

          </div>

          <!-- PRODUCT INFORMATION -->

          <div class="product-info">

            <span class="eyebrow">
              {{ p.categoryName }}
            </span>

            <h3>
              {{ p.name }}
            </h3>

            <p class="muted">
              {{ p.brand || 'Apple' }}
            </p>

            <strong>
              Từ {{ money(p.minPrice) }}
            </strong>

            <p class="muted">
              Có thể bán: {{ p.availableQuantity ?? 0 }} sản phẩm
            </p>

          </div>

        </RouterLink>

      </div>

      <!-- ==================== PAGINATION ==================== -->

      <div
        v-if="results.totalPages > 1"
        class="pager"
      >

        <!-- PREVIOUS PAGE -->

        <button
          :disabled="filter.page === 0 || loading"
          @click="go(filter.page - 1)"
        >
          Trước
        </button>

        <!-- CURRENT PAGE -->

        <span>
          Trang {{ filter.page + 1 }}
          / {{ results.totalPages }}
        </span>

        <!-- NEXT PAGE -->

        <button
          :disabled="
            filter.page + 1 >= results.totalPages || loading
          "
          @click="go(filter.page + 1)"
        >
          Sau
        </button>

      </div>

    </section>

  </div>

</template>
