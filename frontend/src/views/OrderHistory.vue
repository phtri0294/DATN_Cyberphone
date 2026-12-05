<!-- Task: S4-07 | Owner roadmap: Sang | AI-assisted continuation -->
<script setup>
import { ref,onMounted,computed } from 'vue'
import TablePagination from '../components/TablePagination.vue'
import { orderApi,errorText } from '../services/api'
import { money } from '../stores/cart'
const orders=ref([]),error=ref(''),loading=ref(true),page=ref(1),pageSize=ref(10)
const paged=computed(()=>orders.value.slice((page.value-1)*pageSize.value,page.value*pageSize.value))
onMounted(async()=>{try{orders.value=await orderApi.mine()}catch(e){error.value=errorText(e)}finally{loading.value=false}})
</script>
<template>
  <section class="section-heading"><span class="eyebrow">Tài khoản của tôi</span><h1>Đơn hàng đã đặt</h1></section>
  <p v-if="loading" class="notice">Đang tải…</p><p v-if="error" class="alert">{{ error }}</p>
  <p v-if="!loading && !orders.length" class="notice">Bạn chưa có đơn hàng nào.</p>
  <div v-for="o in paged" :key="o.id" class="panel order-row"><div><strong>Đơn #{{ o.id }}</strong><p class="muted">{{ o.createdAt }} · {{ o.status }}</p></div><div><strong>{{ money(o.total) }}</strong><RouterLink class="action-link" :to="'/orders/'+o.id">Xem chi tiết</RouterLink></div></div>
<TablePagination v-model:page="page" v-model:page-size="pageSize" :total="orders.length" />
</template>
