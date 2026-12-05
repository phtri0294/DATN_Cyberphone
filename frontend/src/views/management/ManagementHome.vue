<script setup>
import { computed, onMounted, ref } from 'vue'
import { errorText, managementApi } from '../../services/api'
import { money } from '../../stores/cart'

const data = ref({})
const busy = ref(true)
const error = ref('')
const updatedAt = ref('')

const cards = computed(() => {
  const result = []
  if (Object.hasOwn(data.value, 'totalOrders')) {
    result.push(
      { label: 'Tổng số đơn', value: data.value.totalOrders, detail: 'Toàn bộ đơn hàng', to: '/management/orders', icon: '▤' },
      { label: 'Chờ xác nhận', value: data.value.pendingOrders, detail: `Trong ${data.value.orderSampleSize} đơn mới nhất`, to: '/management/orders', icon: '◷' },
      { label: 'Đang xử lý', value: data.value.processingOrders, detail: `Trong ${data.value.orderSampleSize} đơn mới nhất`, to: '/management/orders', icon: '▣' },
      { label: 'Chuyển khoản chưa trả', value: data.value.unpaidTransfers, detail: `Trong ${data.value.orderSampleSize} đơn mới nhất`, to: '/management/orders', icon: '◉' }
    )
  }
  if (Object.hasOwn(data.value, 'reviewsPending')) {
    result.push({
      label: 'Đánh giá chờ duyệt',
      value: data.value.reviewsPending,
      detail: 'Tổng số đánh giá đang chờ',
      to: '/management/features?tab=reviews',
      icon: '☆'
    })
  }
  if (Object.hasOwn(data.value, 'lowStock')) {
    result.push({
      label: 'SKU tồn thấp',
      value: data.value.lowStock.length,
      detail: `Trong ${data.value.stockSampleSize} dòng tồn kho đầu tiên`,
      to: '/management/warehouse',
      icon: '▥'
    })
  }
  return result
})

async function load() {
  busy.value = true
  error.value = ''
  data.value = {}
  try {
    data.value = await managementApi.overview()
    updatedAt.value = new Intl.DateTimeFormat('vi-VN', {
      dateStyle: 'short',
      timeStyle: 'short'
    }).format(new Date())
  } catch (cause) {
    error.value = errorText(cause)
  } finally {
    busy.value = false
  }
}

onMounted(load)
</script>

<template>
  <section class="mg-page-head">
    <div>
      <span class="mg-kicker">CYBERPHONE MANAGEMENT</span>
      <h1>Tổng quan hoạt động</h1>
      <p>Số liệu lấy từ các API nghiệp vụ mà tài khoản hiện tại được phép truy cập.</p>
    </div>
    <button type="button" :disabled="busy" @click="load">
      {{ busy ? 'Đang tải…' : '↻ Làm mới' }}
    </button>
  </section>

  <p v-if="error" class="alert" role="alert">{{ error }}</p>
  <p v-if="busy" class="notice" role="status">Đang tải tổng quan…</p>

  <template v-else>
    <section v-if="data.warnings?.length" class="mg-dashboard-warnings" aria-live="polite">
      <strong>Một số nguồn dữ liệu chưa tải được:</strong>
      <p v-for="warning in data.warnings" :key="warning.label">
        {{ warning.label }}: {{ warning.message }}
      </p>
    </section>

    <div v-if="cards.length" class="mg-kpi-grid">
      <RouterLink v-for="card in cards" :key="card.label" :to="card.to" class="mg-kpi-card">
        <span class="mg-kpi-icon" aria-hidden="true">{{ card.icon }}</span>
        <small>{{ card.label }}</small>
        <strong>{{ card.value ?? 0 }}</strong>
        <span class="muted">{{ card.detail }} · Xem chi tiết ›</span>
      </RouterLink>
    </div>
    <p v-else class="notice">
      Chưa có dữ liệu dashboard khả dụng cho quyền hiện tại.
    </p>

    <div class="mg-two-col">
      <section v-if="data.recentOrders" class="panel">
        <div class="flex-head">
          <div>
            <h2>Đơn hàng mới nhất</h2>
            <p class="muted">Hiển thị tối đa 8 đơn trong trang dữ liệu gần nhất.</p>
          </div>
          <RouterLink to="/management/orders">Xem tất cả</RouterLink>
        </div>
        <div class="overflow">
          <table>
            <thead>
              <tr><th>Mã đơn</th><th>Khách hàng</th><th>Trạng thái</th><th>Thanh toán</th><th>Giá trị</th></tr>
            </thead>
            <tbody>
              <tr v-for="order in data.recentOrders" :key="order.id">
                <td>#{{ order.code }}</td>
                <td>{{ order.customer }}</td>
                <td>{{ order.status }}</td>
                <td>{{ order.paymentStatus }}</td>
                <td>{{ money(order.total) }}</td>
              </tr>
            </tbody>
          </table>
          <p v-if="!data.recentOrders.length" class="muted">Chưa có đơn hàng.</p>
        </div>
      </section>

      <section v-if="data.ordersByStatus" class="panel">
        <div class="flex-head">
          <div>
            <h2>Trạng thái đơn hàng</h2>
            <p class="muted">Phân bổ trong {{ data.orderSampleSize }} đơn mới nhất.</p>
          </div>
          <RouterLink to="/management/orders">Đơn hàng</RouterLink>
        </div>
        <div v-for="status in data.ordersByStatus" :key="status.status" class="mg-chart-row">
          <span>{{ status.status }} ({{ status.orders }})</span>
          <div class="mg-bar-track">
            <div
              class="mg-bar"
              :style="{ width: `${Math.round(100 * status.orders / Math.max(1, data.orderSampleSize))}%` }"
            />
          </div>
        </div>
        <p v-if="!data.ordersByStatus.length" class="muted">Chưa có dữ liệu đơn hàng.</p>
      </section>

      <section v-if="data.lowStock" class="panel">
        <div class="flex-head">
          <div>
            <h2>Cảnh báo tồn kho</h2>
            <p class="muted">Tồn khả dụng không quá 5, trong trang dữ liệu kho hiện tại.</p>
          </div>
          <RouterLink to="/management/warehouse">Vào kho</RouterLink>
        </div>
        <div v-for="item in data.lowStock" :key="item.id" class="mg-alert-row">
          <div><strong>{{ item.sku }}</strong><small>{{ item.productName || 'Sản phẩm' }}</small></div>
          <b :class="{ 'mg-zero': item.availableQuantity <= 0 }">Còn {{ item.availableQuantity }}</b>
        </div>
        <p v-if="!data.lowStock.length" class="muted">
          Không có SKU tồn thấp trong {{ data.stockSampleSize }} dòng đã tải.
        </p>
      </section>
    </div>

    <p class="mg-info">
      Không hiển thị doanh thu tổng hợp vì backend hiện chưa cung cấp endpoint báo cáo doanh thu.
      Một số chỉ số được tính trên trang đơn hàng/tồn kho đã tải; xem nhãn từng mục để biết phạm vi.
      <span v-if="updatedAt"> Cập nhật lúc {{ updatedAt }}.</span>
    </p>
  </template>
</template>
