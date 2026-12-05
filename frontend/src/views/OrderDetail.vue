<!-- Task: S4-07 | Owner roadmap: Sang | AI-assisted continuation -->
<script setup>
import { ref, onMounted, watch } from 'vue'
import { useRoute } from 'vue-router'
import { session, orderApi, paymentInfoApi, errorText } from '../services/api'
import { money } from '../stores/cart'
import { printOrderDocument } from '../utils/printDocuments.js'
const route=useRoute(), order=ref(null), error=ref(''), loading=ref(false), paymentInfo=ref(null)
const cancelBusy=ref(false),cancelReason=ref(''),showCancel=ref(false)
const token=ref(sessionStorage.getItem(`cyberphone_guest_order_${route.params.id}`) || '')
async function load() {
  loading.value=true;error.value=''
  try {
    if(session.token){
      try{order.value=await orderApi.mineDetail(route.params.id)}
      catch(e){
        if(token.value && e.response?.status===404)order.value=await orderApi.guest(route.params.id,token.value)
        else throw e
      }
    }else order.value=await orderApi.guest(route.params.id,token.value)
    if(order.value?.paymentMethod==='BANK_TRANSFER')paymentInfo.value=await paymentInfoApi.get()
    if (!session.token && token.value) sessionStorage.setItem(`cyberphone_guest_order_${route.params.id}`,token.value)
  } catch (e) { error.value=errorText(e) } finally { loading.value=false }
}
async function cancelOrder() {
  if(cancelBusy.value || cancelReason.value.trim().length<5 || cancelReason.value.trim().length>500)return
  if(!confirm('Xác nhận hủy đơn #'+order.value.id+'? Tồn giữ chỗ sẽ được hoàn lại.'))return
  cancelBusy.value=true;error.value=''
  try{await orderApi.cancelMine(order.value.id,cancelReason.value.trim());showCancel.value=false;await load()}
  catch(e){error.value=errorText(e)}finally{cancelBusy.value=false}
}
function copyToken() { if (token.value && navigator.clipboard) navigator.clipboard.writeText(token.value) }
onMounted(load)
watch(()=>route.params.id,load)
</script>
<template>
  <section class="section-heading"><span class="eyebrow">Chi tiết đơn hàng</span><h1>Đơn #{{ route.params.id }}</h1></section>
  <form v-if="!session.token && !order" class="panel token-form" @submit.prevent="load"><label>Mã tra cứu bí mật (được lưu trong trình duyệt sau khi đặt hàng)<input v-model.trim="token" placeholder="Dán mã tra cứu" /></label><button class="primary">Tra cứu</button></form>
  <p v-if="loading" class="notice">Đang kiểm tra đơn hàng…</p>
  <p v-if="error" class="alert" role="alert">{{ error }}</p>
  <div v-if="order" class="v8-print-actions"><button type="button" class="v7-action v7-action-view" @click="printOrderDocument(order)">In / Lưu PDF phiếu xác nhận đơn</button><p class="muted">Đây là phiếu xác nhận đơn hàng, không phải hóa đơn VAT.</p></div><div v-if="order" class="checkout-layout">
    <div class="panel"><h2>Trạng thái: <span class="status">{{ order.status }}</span></h2><p><strong>Người nhận:</strong> {{ order.contactName }}</p><p><strong>Điện thoại:</strong> {{ order.phone }}</p><p><strong>Hình thức:</strong> {{ order.fulfillment === 'PICKUP' ? 'Nhận tại quầy' : 'Giao tận nơi' }}</p><p v-if="order.address"><strong>Địa chỉ:</strong> {{ order.address }}</p><div v-if="session.token && ['PENDING','CONFIRMED'].includes(order.status) && order.paymentStatus==='UNPAID'" class="cancel-section">
      <button type="button" @click="showCancel=!showCancel">{{ showCancel?'Đóng':'Yêu cầu hủy đơn' }}</button>
      <form v-if="showCancel" @submit.prevent="cancelOrder"><label>Lý do hủy (bắt buộc)
      <textarea v-model.trim="cancelReason" minlength="5" maxlength="500" required placeholder="Ví dụ: Đặt nhầm phiên bản sản phẩm" /></label>
      <button type="submit" class="primary" :disabled="cancelBusy || cancelReason.trim().length<5">{{ cancelBusy?'Đang hủy…':'Xác nhận hủy đơn' }}</button></form></div><h3>Sản phẩm</h3><div v-for="line in order.lines" :key="line.variantId" class="order-mini"><div>{{ line.productName }}<small class="muted"> · {{ line.sku }} × {{ line.quantity }}</small></div><strong>{{ money(line.lineTotal) }}</strong></div></div>
    <aside class="panel"><h2>Thanh toán {{ order.paymentMethod==='BANK_TRANSFER' ? 'chuyển khoản' : 'COD' }}</h2>
    <p><strong>Trạng thái:</strong> {{ order.paymentStatus || 'UNPAID' }}</p>
    <div v-if="order.paymentMethod==='BANK_TRANSFER' && order.paymentStatus!=='PAID'" class="notice">
      <img v-if="paymentInfo?.qrImageUrl" class="payment-qr" :src="paymentInfo.qrImageUrl" alt="Mã QR chuyển khoản do cửa hàng cung cấp" />
      <p v-if="paymentInfo?.demoMode" class="alert" role="alert"><strong>THÔNG TIN DEMO — KHÔNG CHUYỂN TIỀN THẬT.</strong> Ảnh QR hiện tại chỉ để thử giao diện; nhóm phải thay bằng thông tin đã xác minh.</p>
      <p v-if="paymentInfo?.configured"><strong>Ngân hàng:</strong> {{ paymentInfo.bankName }}<br><strong>Chủ tài khoản:</strong> {{ paymentInfo.accountHolder }}<br><strong>Số tài khoản:</strong> {{ paymentInfo.accountNumber }}</p>
      <p v-else>Chưa cấu hình đầy đủ QR/tài khoản ngân hàng của cửa hàng. Vui lòng liên hệ nhân viên trước khi chuyển tiền.</p>
      <strong>Nội dung chuyển khoản: CYBERPHONE {{ order.id }}</strong><p>Chỉ nhân viên đối chiếu tiền thực nhận mới xác nhận thanh toán.</p>
    </div>
    <div class="order-mini"><span>Phí giao hàng</span><strong>{{ money(order.shippingFee) }}</strong></div><div class="order-mini"><span>Tạm tính</span><strong>{{ money(order.subtotal) }}</strong></div><div class="order-mini"><span>Giảm giá</span><strong>− {{ money(order.discount) }}</strong></div><hr/><h2>{{ money(order.total) }}</h2><h3>Lịch sử trạng thái</h3><ol class="timeline"><li v-for="(h,i) in order.history" :key="i"><strong>{{ h.toStatus }}</strong><small class="muted"> · {{ h.changedAt }}</small><p>{{ h.note }}</p></li></ol><p v-if="!session.token" class="notice">Hãy lưu mã tra cứu bí mật trên thiết bị này; đừng chia sẻ với người khác.</p><button v-if="!session.token" type="button" @click="copyToken">Sao chép mã tra cứu</button></aside>
  </div>
</template>
