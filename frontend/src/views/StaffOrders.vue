<!-- Task: S3-06/S4-01/S4-04 | Owner roadmap: Tuấn/Sang | AI-assisted continuation -->
<script setup>
import { ref,onMounted,computed,watch } from 'vue'
import { useRoute,useRouter } from 'vue-router'
const route=useRoute(),router=useRouter()
import { orderApi,errorText,hasPermission,operationsApi } from '../services/api'
import { money } from '../stores/cart'
import ManagementTableToolbar from '../components/ManagementTableToolbar.vue'
import StatusTag from '../components/StatusTag.vue'
import TablePagination from '../components/TablePagination.vue'
import { printOrderDocument } from '../utils/printDocuments.js'
const orders=ref([]),selected=ref(null),filter=ref(''),keyword=ref(''),paymentStatus=ref(''),busy=ref(false),error=ref(''),notice=ref('')
const page=ref(1),pageSize=ref(10)
const filteredOrders=computed(()=>orders.value.filter(o=>`${o.id} ${o.contactName} ${o.phone}`.toLowerCase().includes(keyword.value.toLowerCase())&&(!paymentStatus.value||o.paymentStatus===paymentStatus.value)&&(!filter.value||o.status===filter.value)))
const pagedOrders=computed(()=>filteredOrders.value.slice((page.value-1)*pageSize.value,page.value*pageSize.value))
watch([keyword,filter,paymentStatus,pageSize],()=>page.value=1)
const canManage=hasPermission('ORDER_MANAGE')
const canFulfill=hasPermission('ORDER_MANAGE')
const actions = {
  PENDING:[['CONFIRM','Xác nhận'],['CANCEL','Hủy đơn']],
  CONFIRMED:[['PREPARE','Chuẩn bị hàng'],['CANCEL','Hủy đơn']],
  PREPARING:[['FULFILL','Xuất kho / giao hàng'],['CANCEL','Hủy đơn']],
  SHIPPED:[['COMPLETE','Hoàn thành']],
  PICKUP_READY:[['COMPLETE','Đã nhận tại quầy']]
}
async function load(){ error.value='';try{orders.value=await orderApi.staff(filter.value)}catch(e){error.value=errorText(e)} }
async function openOrder(id){ error.value='';try{selected.value=await orderApi.staffDetail(id);if(String(route.query.order)!==String(id))await router.push({path:'/management/orders',query:{order:id}})}catch(e){error.value=errorText(e)} }
function closeOrder(){selected.value=null;router.push('/management/orders')}
async function move(action){
  if (!selected.value || busy.value || !confirm('Xác nhận hành động '+action+' cho đơn #'+selected.value.id+'?'))return
  busy.value=true;error.value='';notice.value=''
  let reason='Thao tác từ màn hình nhân viên'
  if(action==='CANCEL') {
    const value=prompt('Nhập lý do hủy đơn (tối thiểu 5 ký tự):')
    if(value===null) {busy.value=false;return}
    if(value.trim().length<5){busy.value=false;error.value='Lý do hủy tối thiểu 5 ký tự';return}
    reason=value.trim()
  }
  try {selected.value=await orderApi.transition(selected.value.id,action,reason);notice.value='Đã cập nhật đơn #'+selected.value.id;await load()}catch(e){error.value=errorText(e)}finally{busy.value=false}
}
async function confirmPaid(){ if(!selected.value||!confirm('Bạn đã kiểm tra tiền thực nhận vào ngân hàng?'))return;
  try{await operationsApi.confirmPayment(selected.value.id,'Đã đối chiếu chuyển khoản thủ công');await openOrder(selected.value.id);await load();notice.value='Đã xác nhận thu tiền'}catch(e){error.value=errorText(e)}
}
onMounted(async()=>{await load();if(route.query.order)await openOrder(route.query.order)})
watch(()=>route.query.order,async id=>{if(id)await openOrder(id);else selected.value=null})
</script>
<template>
  <section class="section-heading"><span class="eyebrow">Nhân viên · Quản lý đơn hàng</span><h1>Đơn hàng</h1><p class="muted">Chỉ chuyển trạng thái theo quy trình và quyền của nhân viên.</p></section>
  <div v-if="!selected" class="panel"><ManagementTableToolbar v-model:search="keyword" v-model:filter-one="filter" v-model:filter-two="paymentStatus" placeholder="Tìm mã đơn, tên, SĐT" filter-one-label="Trạng thái đơn" filter-two-label="Thanh toán" :filter-one-options="['PENDING','CONFIRMED','PREPARING','SHIPPED','PICKUP_READY','COMPLETED','CANCELLED']" :filter-two-options="['PAID','UNPAID']" @update:filter-one="load" @refresh="load" />
    <div class="overflow"><table><thead><tr><th>STT</th><th>Mã đơn</th><th>Khách hàng</th><th>Nhận hàng</th><th>Trạng thái đơn</th><th>Thanh toán</th><th>Giá trị</th><th>Thao tác</th></tr></thead><tbody><tr v-for="(o,i) in pagedOrders" :key="o.id"><td>{{(page-1)*pageSize+i+1}}</td><td>#{{o.id}}</td><td><strong>{{o.contactName}}</strong><small>{{o.phone}}</small></td><td><StatusTag :value="o.fulfillment" /></td><td><StatusTag :value="o.status" /></td><td><StatusTag :value="o.paymentStatus" /></td><td>{{money(o.total)}}</td><td><button class="v7-action v7-action-view" @click="openOrder(o.id)">Xem / xử lý</button></td></tr></tbody></table></div><TablePagination v-model:page="page" v-model:page-size="pageSize" :total="filteredOrders.length" />
    <p v-if="!filteredOrders.length" class="notice">Không có đơn phù hợp.</p>
  </div>
  <p v-if="error" class="alert" role="alert">{{ error }}</p><p v-if="notice" class="success">{{ notice }}</p>
  <div v-if="selected" class="panel selected-order"><button @click="closeOrder">← Danh sách đơn hàng</button><div class="flex-head"><h2>Chi tiết #{{ selected.id }} <span class="status">{{ selected.status }}</span></h2><div class="v7-action-set"><button type="button" class="v7-action v7-action-view" @click="printOrderDocument(selected)">In / Lưu PDF</button><button @click="closeOrder">Đóng</button></div></div>
    <p>{{ selected.contactName }} · {{ selected.phone }} · {{ selected.fulfillment }}</p>
    <p v-if="selected.address">{{ selected.address }}</p>
    <div v-for="x in selected.lines" :key="x.variantId" class="order-mini"><span>{{ x.productName }} · {{ x.sku }} × {{ x.quantity }}</span><strong>{{ money(x.lineTotal) }}</strong></div>
    <h3>Tổng: {{ money(selected.total) }}</h3>
    <p>Thanh toán: {{ selected.paymentMethod }} · {{ selected.paymentStatus }}</p>
    <button class="v7-action v7-action-confirm" v-if="selected.paymentMethod==='BANK_TRANSFER' && selected.paymentStatus==='UNPAID' && hasPermission('PAYMENT_CONFIRM')" @click="confirmPaid">Xác nhận đã nhận chuyển khoản</button>
    <div class="action-group"><button v-for="[action,label] in (actions[selected.status] || []).filter(([action])=>hasPermission(action==='CANCEL'?'ORDER_VIEW':'ORDER_MANAGE'))" :key="action" :class="['v7-action',action==='CANCEL'?'v7-action-danger':'v7-action-confirm']" :disabled="busy" @click="move(action)">{{ label }}</button></div>
    <h3>Lịch sử</h3><ol class="timeline"><li v-for="(h,i) in selected.history" :key="i">{{ h.toStatus }} · {{ h.changedAt }} <span v-if="h.note">— {{ h.note }}</span></li></ol>
  </div>
</template>
