<!-- Task: S2-11 | Sang -->

<script setup>
import { hasPermission } from '../services/api'
import { ref, reactive, onMounted } from 'vue'
import { adminApi, catalogApi, errorText } from '../services/api'

// ==================== STATE ====================

const categories = ref([])
const products = ref([])
const loading = ref(true)
const busy = ref(false)
const error = ref('')
const notice = ref('')

const selectedProduct = ref(null)
const selectedCategory = ref(null)
const selectedVariant = ref(null)

// ==================== FORMS ====================

const categoryForm = reactive({
  name: '',
  description: '',
  active: true
})

const productForm = reactive({
  categoryId: '',
  name: '',
  brand: 'Apple',
  description: '',
  active: true
})

const variantForm = reactive({
  sku: '',
  color: '',
  storage: '',
  ram: '',
  price: 0,
  imageUrl: '',
  status: 'ACTIVE'
})

// ==================== UTILITIES ====================

const money = n =>
  new Intl.NumberFormat('vi-VN', {
    style: 'currency',
    currency: 'VND'
  }).format(n || 0)

// ==================== LOAD DATA ====================

async function load() {
  loading.value = true
  error.value = ''

  try {
    [categories.value, products.value] = await Promise.all([
      hasPermission('CATEGORY_VIEW') ? adminApi.categories() : catalogApi.categories(),
      adminApi.products()
    ])
  } catch (e) {
    error.value = errorText(e)
  } finally {
    loading.value = false
  }
}

onMounted(load)

// ==================== CATEGORY ====================

function editCategory(c) {
  selectedCategory.value = c.id

  Object.assign(categoryForm, {
    name: c.name,
    description: c.description || '',
    active: c.active
  })
}

function resetCategory() {
  selectedCategory.value = null

  Object.assign(categoryForm, {
    name: '',
    description: '',
    active: true
  })
}

// ==================== PRODUCT ====================

function editProduct(p) {
  selectedProduct.value = p.id

  Object.assign(productForm, {
    categoryId: p.categoryId,
    name: p.name,
    brand: p.brand || '',
    description: p.description || '',
    active: p.active
  })
}

function resetProduct() {
  selectedProduct.value = null
  selectedVariant.value = null

  Object.assign(productForm, {
    categoryId: '',
    name: '',
    brand: 'Apple',
    description: '',
    active: true
  })
}

// ==================== VARIANT ====================

function editVariant(v, p) {
  selectedProduct.value = p.id
  selectedVariant.value = v.id

  Object.assign(variantForm, {
    sku: v.sku,
    color: v.color || '',
    storage: v.storage || '',
    ram: v.ram || '',
    price: v.price,
    imageUrl: v.imageUrl || '',
    status: v.status
  })
}

function newVariant(p) {
  selectedProduct.value = p.id
  selectedVariant.value = null

  Object.assign(variantForm, {
    sku: '',
    color: '',
    storage: '',
    ram: '',
    price: 0,
    imageUrl: '',
    status: 'ACTIVE'
  })
}

// ==================== EXECUTE API ====================

async function execute(fn, message) {
  busy.value = true
  notice.value = ''
  error.value = ''

  try {
    await fn()
    notice.value = message
    await load()
  } catch (e) {
    error.value = errorText(e)
  } finally {
    busy.value = false
  }
}

// ==================== SAVE CATEGORY ====================

function saveCategory() {
  execute(
    () =>
      selectedCategory.value
        ? adminApi.updateCategory(
            selectedCategory.value,
            categoryForm
          )
        : adminApi.addCategory(categoryForm),
    'Đã lưu danh mục'
  )
}

// ==================== SAVE PRODUCT ====================

function saveProduct() {
  execute(
    () =>
      selectedProduct.value
        ? adminApi.updateProduct(
            selectedProduct.value,
            productForm
          )
        : adminApi.addProduct(productForm),
    'Đã lưu sản phẩm'
  )
}

// ==================== SAVE VARIANT ====================

function saveVariant() {
  if (!selectedProduct.value) {
    error.value = 'Chọn sản phẩm trước'
    return
  }

  execute(
    () =>
      selectedVariant.value
        ? adminApi.updateVariant(
            selectedVariant.value,
            variantForm
          )
        : adminApi.addVariant(
            selectedProduct.value,
            variantForm
          ),
    'Đã lưu SKU'
  )
}

// ==================== HIDE CATEGORY ====================

function hideCategory(c) {
  if (
    confirm(
      'Ẩn danh mục và toàn bộ sản phẩm trong danh mục khỏi catalog?'
    )
  ) {
    execute(
      () => adminApi.hideCategory(c.id),
      'Đã ẩn danh mục'
    )
  }
}

// ==================== HIDE PRODUCT ====================

function hideProduct(p) {
  if (confirm('Ẩn sản phẩm khỏi catalog?')) {
    execute(
      () => adminApi.hideProduct(p.id),
      'Đã ẩn sản phẩm'
    )
  }
}

// ==================== HIDE VARIANT ====================

function hideVariant(v) {
  if (confirm('Ẩn SKU khỏi catalog?')) {
    execute(
      () => adminApi.hideVariant(v.id),
      'Đã ẩn SKU'
    )
  }
}
</script>

<template>
  <!-- ==================== PAGE HEADING ==================== -->

  <div class="section-heading">
    <span class="eyebrow">CYBERPHONE ADMIN</span>

    <h1>Quản lý danh mục & iPhone</h1>

    <p class="muted">
      Các thay đổi được lưu xuống SQL Server qua API.
      Kho hàng chỉ được đọc ở Sprint 2.
    </p>
  </div>

  <!-- ==================== NOTIFICATIONS ==================== -->

  <p
    v-if="error"
    role="alert"
    class="alert"
  >
    {{ error }}
  </p>

  <p
    v-if="notice"
    class="success"
  >
    {{ notice }}
  </p>

  <p
    v-if="loading"
    class="notice"
  >
    Đang tải dữ liệu quản trị...
  </p>

  <!-- ==================== ADMIN GRID ==================== -->

  <div class="admin-grid">

    <!-- ==================== CATEGORIES ==================== -->

    <section v-if="hasPermission('CATEGORY_VIEW')" class="panel">

      <div class="flex-head">
        <h2>Danh mục</h2>

        <button v-if="hasPermission('CATEGORY_CREATE')" @click="resetCategory">
          + Tạo mới
        </button>
      </div>

      <!-- CATEGORY FORM -->

      <form v-if="hasPermission(selectedCategory ? 'CATEGORY_UPDATE' : 'CATEGORY_CREATE')" @submit.prevent="saveCategory">

        <label>
          Tên danh mục

          <input
            v-model.trim="categoryForm.name"
            required
            maxlength="150"
          />
        </label>

        <label>
          Mô tả

          <textarea
            v-model="categoryForm.description"
            rows="2"
            maxlength="4000"
          ></textarea>
        </label>

        <label class="check">
          <input
            v-model="categoryForm.active"
            type="checkbox"
          />

          Hiển thị trên catalog
        </label>

        <button
          class="primary"
          :disabled="busy"
        >
          {{
            selectedCategory
              ? 'Lưu thay đổi'
              : 'Tạo danh mục'
          }}
        </button>

      </form>

      <!-- CATEGORY LIST -->

      <div class="admin-list">

        <div
          v-for="c in categories"
          :key="c.id"
          class="admin-row"
        >

          <div>
            <strong>{{ c.name }}</strong>

            <small>
              {{
                c.active
                  ? 'Đang hiển thị'
                  : 'Đã ẩn'
              }}
            </small>
          </div>

          <div class="actions">

            <button v-if="hasPermission('CATEGORY_UPDATE')" @click="editCategory(c)">
              Sửa
            </button>

            <button
              v-if="hasPermission('CATEGORY_UPDATE')" :disabled="!c.active || busy"
              @click="hideCategory(c)"
            >
              Ẩn
            </button>

          </div>

        </div>

      </div>

    </section>

    <!-- ==================== PRODUCTS ==================== -->

    <section class="panel">

      <div class="flex-head">
        <h2>Sản phẩm</h2>

        <button v-if="hasPermission('PRODUCT_CREATE')" @click="resetProduct">
          + Tạo mới
        </button>
      </div>

      <!-- PRODUCT FORM -->

      <form v-if="hasPermission(selectedProduct ? 'PRODUCT_UPDATE' : 'PRODUCT_CREATE')" @submit.prevent="saveProduct">

        <label>
          Danh mục

          <select
            v-model.number="productForm.categoryId"
            required
          >

            <option
              value=""
              disabled
            >
              Chọn danh mục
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

        <label>
          Tên iPhone

          <input
            v-model.trim="productForm.name"
            required
            maxlength="200"
          />
        </label>

        <label>
          Thương hiệu

          <input
            v-model.trim="productForm.brand"
            maxlength="100"
          />
        </label>

        <label>
          Mô tả

          <textarea
            v-model="productForm.description"
            rows="2"
            maxlength="4000"
          ></textarea>
        </label>

        <label class="check">
          <input
            v-model="productForm.active"
            type="checkbox"
          />

          Hiển thị sản phẩm
        </label>

        <button
          class="primary"
          :disabled="busy"
        >
          {{
            selectedProduct
              ? 'Lưu sản phẩm'
              : 'Tạo sản phẩm'
          }}
        </button>

      </form>

      <!-- PRODUCT LIST -->

      <div class="admin-list">

        <div
          v-for="p in products"
          :key="p.id"
          class="admin-row"
        >

          <div>
            <strong>{{ p.name }}</strong>

            <small>
              {{ p.active ? 'Hiển thị' : 'Đã ẩn' }}
              · {{ p.variants.length }} SKU
            </small>
          </div>

          <div class="actions">

            <button v-if="hasPermission('PRODUCT_UPDATE')" @click="editProduct(p)">
              Sửa
            </button>

            <button v-if="hasPermission('PRODUCT_CREATE')" @click="newVariant(p)">
              + SKU
            </button>

            <button
              v-if="hasPermission('PRODUCT_UPDATE')" :disabled="!p.active || busy"
              @click="hideProduct(p)"
            >
              Ẩn
            </button>

          </div>

        </div>

      </div>

    </section>

  </div>

  <!-- ==================== VARIANTS ==================== -->

  <section class="panel variants-panel">

    <div class="flex-head">

      <h2>Phiên bản SKU</h2>

      <span class="muted">
        {{
          selectedVariant
            ? 'Đang sửa SKU #' + selectedVariant
            : 'Chọn một sản phẩm bằng nút + SKU'
        }}
      </span>

    </div>

    <p
      v-if="!selectedProduct"
      class="muted"
    >
      Chọn sản phẩm trong danh sách phía trên
      trước khi tạo SKU.
    </p>

    <!-- VARIANT FORM -->

    <form
      v-if="hasPermission(selectedVariant ? 'PRODUCT_UPDATE' : 'PRODUCT_CREATE')"
      class="variant-form"
      @submit.prevent="saveVariant"
    >

      <label>
        SKU

        <input
          v-model.trim="variantForm.sku"
          required
          maxlength="100"
        />
      </label>

      <label>
        Màu

        <input
          v-model.trim="variantForm.color"
          maxlength="100"
        />
      </label>

      <label>
        Dung lượng

        <input
          v-model.trim="variantForm.storage"
          maxlength="50"
        />
      </label>

      <label>
        RAM

        <input
          v-model.trim="variantForm.ram"
          maxlength="50"
        />
      </label>

      <label>
        Giá VNĐ

        <input
          v-model.number="variantForm.price"
          type="number"
          min="0"
          step="0.01"
          required
        />
      </label>

      <label>
        URL ảnh

        <input
          v-model.trim="variantForm.imageUrl"
          type="url"
          maxlength="1000"
        />
      </label>

      <label>
        Trạng thái

        <select v-model="variantForm.status">

          <option value="ACTIVE">
            ACTIVE
          </option>

          <option value="HIDDEN">
            HIDDEN
          </option>

        </select>
      </label>

      <button
        class="primary"
        :disabled="busy || !selectedProduct"
      >
        {{
          selectedVariant
            ? 'Cập nhật SKU'
            : 'Tạo SKU'
        }}
      </button>

    </form>

    <!-- ==================== SKU LIST ==================== -->

    <div
      v-for="p in products"
      :key="p.id"
      class="sku-group"
    >

      <h3>{{ p.name }}</h3>

      <div
        v-for="v in p.variants"
        :key="v.id"
        class="admin-row"
      >

        <div>

          <strong>{{ v.sku }}</strong>

          <small>
            {{ v.storage }}
            · {{ v.color }}
            · {{ money(v.price) }}
            · {{ v.status }}
            · Tồn {{ v.stockQuantity }}
          </small>

        </div>

        <div class="actions">

          <button @click="editVariant(v, p)">
            Sửa
          </button>

          <button
            :disabled="v.status !== 'ACTIVE' || busy"
            @click="hideVariant(v)"
          >
            Ẩn
          </button>

        </div>

      </div>

    </div>

  </section>

</template>