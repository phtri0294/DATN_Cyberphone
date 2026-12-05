<!-- Task: S5-03 | Owner roadmap: Tuấn | AI-assisted continuation -->
<script setup>
import { ref,onMounted } from 'vue'
import { orderApi,errorText } from '../services/api'
import { money } from '../stores/cart'
const data=ref(null),error=ref(''),loading=ref(true)
onMounted(async()=>{try{data.value=await orderApi.dashboard()}catch(e){error.value=errorText(e)}finally{loading.value=false}})
</script>
<template>
  <section class="section-heading"><span class="eyebrow">Quản lý · Báo cáo MVP</span><h1>Tổng quan đơn hàng</h1><p class="muted">Dữ liệu lấy trực tiếp từ SQL Server, không dùng số liệu giả lập.</p></section>
  <p v-if="loading" class="notice">Đang tải…</p><p v-if="error" class="alert">{{ error }}</p>
  <template v-if="data"><div class="kpi-grid"><div class="panel"><p class="muted">Đơn không hủy</p><h1>{{ data.nonCancelledOrders }}</h1></div><div class="panel"><p class="muted">Tổng giá trị ước tính</p><h1>{{ money(data.estimatedRevenue) }}</h1></div><div class="panel"><p class="muted">Doanh thu thực thu</p><h1>{{ money(data.paidRevenue) }}</h1></div></div><p class="notice">{{ data.definition }}</p><div class="panel"><h2>Phân bổ trạng thái</h2><table><thead><tr><th>Trạng thái</th><th>Số đơn</th><th>Tổng giá trị</th></tr></thead><tbody><tr v-for="s in data.ordersByStatus" :key="s.status"><td>{{ s.status }}</td><td>{{ s.orders }}</td><td>{{ money(s.amount) }}</td></tr></tbody></table></div></template>
</template>
