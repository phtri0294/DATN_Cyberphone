<!-- Task: S3-03/S3-05 | Owner roadmap: Sang/Dũng | AI-assisted continuation -->
<script setup>
import { reactive, ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { cart, clearCart, money, promotion, estimatedPromotion } from '../stores/cart'
import { cartApi, orderApi, paymentInfoApi, session, errorText } from '../services/api'
const router=useRouter()
const form=reactive({fullName:session.user?.fullName===session.user?.username?'':(session.user?.fullName||''),phone:'',address:'',fulfillment:'DELIVERY',paymentMethod:'COD',discountCode:promotion.code||''})
const busy=ref(false), error=ref(''), paymentInfo=ref(null)
const canPlaceOrder=computed(()=>Boolean(session.token && session.user?.roles?.length))
const subtotal=computed(() => cart.items.reduce((a,x)=>a+Number(x.price)*x.quantity,0))
const estimatedDiscount=computed(()=>form.discountCode.trim().toUpperCase()===promotion.code?estimatedPromotion.value:0)
const checkoutKey=ref(crypto.randomUUID())
onMounted(async()=>{try{paymentInfo.value=await paymentInfoApi.get()}catch{}})
async function submit() {
  if (!cart.items.length || busy.value) return
  if (!canPlaceOrder.value) {
    error.value='Bạn cần đăng nhập bằng tài khoản đang có vai trò để đặt hàng.'
    return
  }
  busy.value=true;error.value=''
  try {
    await cartApi.sync(cart.items)
    const result=await orderApi.checkout({ ...form,
      address: form.fulfillment==='PICKUP' ? null : form.address,
      items: cart.items.map(x=>({ variantId:x.variantId, quantity:Number(x.quantity) }))
    },checkoutKey.value)
    const id=result.order.id
    if (result.guestToken) sessionStorage.setItem(`cyberphone_guest_order_${id}`,result.guestToken)
    clearCart()
    await router.push('/orders/'+id)
  } catch(e) {
    error.value=e?.response?.status===403
      ? 'Máy chủ từ chối yêu cầu. Hãy đăng nhập lại và kiểm tra tài khoản còn vai trò được gán cùng quyền ORDER_CREATE.'
      : e?.response?.status===503
        ? 'Máy chủ chưa bật chức năng ghi đơn; cần hoàn tất kiểm tra giao dịch SQL Server trước khi mở checkout.'
        : errorText(e)
  } finally {busy.value=false}
}
</script>
<template>
  <section class="section-heading"><span class="eyebrow">COD / Chuyển khoản · Giao hàng hoặc nhận tại quầy</span><h1>Đặt hàng</h1><p class="muted">Đơn hàng được gắn vào tài khoản đang đăng nhập. Giá và ưu đãi do máy chủ xác nhận.</p></section>
  <p v-if="!cart.items.length" class="notice">Bạn chưa chọn sản phẩm. <RouterLink to="/products">Xem sản phẩm</RouterLink>.</p>
  <form v-else class="checkout-layout" @submit.prevent="submit">
    <div class="panel">
      <h2>Thông tin người nhận</h2>
      <p v-if="!canPlaceOrder" class="alert" role="alert">Đăng nhập bằng tài khoản có vai trò để đặt hàng.</p>
      <label>Họ và tên<input v-model.trim="form.fullName" required maxlength="150" autocomplete="name" /></label>
      <label>Số điện thoại<input v-model.trim="form.phone" required minlength="8" maxlength="20" autocomplete="tel" /></label>
      <label>Phương thức nhận hàng<select v-model="form.fulfillment"><option value="DELIVERY">Giao hàng tận nơi</option><option value="PICKUP">Nhận tại cửa hàng</option></select></label>
      <label v-if="form.fulfillment==='DELIVERY'">Địa chỉ nhận hàng<textarea v-model.trim="form.address" required maxlength="500" rows="3" autocomplete="street-address" /></label>
      <label>Thanh toán<select v-model="form.paymentMethod"><option value="COD">Thanh toán khi nhận hàng (COD)</option><option value="BANK_TRANSFER">Quét QR chuyển khoản (xác nhận thủ công)</option></select></label>
      <div v-if="form.paymentMethod==='BANK_TRANSFER'" class="notice">
      <strong>Thanh toán QR (đối soát thủ công)</strong>
      <p v-if="paymentInfo?.configured">Sau khi tạo đơn, hệ thống hiển thị QR và mã đơn để đối soát. Nếu đang dùng cấu hình DEMO, KHÔNG chuyển tiền thật. Đơn chỉ PAID khi nhân viên kiểm tra thực nhận.</p>
      <p v-else>Chưa có cấu hình QR. Với bản V5 demo, hãy chạy setup-local.ps1 hoặc thêm thông tin ngân hàng mẫu trong config.</p>
      <p v-if="paymentInfo?.demoMode" class="alert"><strong>Đang ở chế độ QR demo. Tuyệt đối không chuyển tiền thật.</strong></p>
      <p v-if="paymentInfo?.configured">{{ paymentInfo.bankName }} · {{ paymentInfo.accountNumber }} · {{ paymentInfo.accountHolder }}</p>
    </div><label>Mã giảm giá (tùy chọn)<input v-model.trim="form.discountCode" maxlength="50" placeholder="Nhập mã" /></label><p v-if="form.discountCode" class="muted">Mã đang chọn: <strong>{{form.discountCode}}</strong>. Có thể thay tại đây; máy chủ sẽ kiểm tra điều kiện mã khi đặt.</p>
      <p v-if="error" class="alert" role="alert">{{ error }}</p>
    </div>
    <aside class="panel"><h2>Đơn hàng</h2><div v-for="line in cart.items" :key="line.variantId" class="order-mini"><span>{{ line.name }} × {{ line.quantity }}</span><strong>{{ money(line.price*line.quantity) }}</strong></div><hr/><div class="order-mini"><span>Phí vận chuyển (dự kiến)</span><strong>{{ money(form.fulfillment==='DELIVERY' ? 30000 : 0) }}</strong></div><div class="order-mini"><span>Tạm tính sản phẩm</span><strong>{{ money(subtotal) }}</strong></div><div v-if="estimatedDiscount>0" class="order-mini"><span>Ước tính giảm giá</span><strong>− {{ money(estimatedDiscount) }}</strong></div><div class="order-mini"><span>Dự kiến phải trả</span><strong>{{money(Math.max(0,subtotal-estimatedDiscount)+(form.fulfillment==='DELIVERY'?30000:0))}}</strong></div><p class="muted">Máy chủ tính lại giá, tồn và ưu đãi khi xác nhận.</p><button type="submit" class="primary" :disabled="busy || !canPlaceOrder || (form.paymentMethod==='BANK_TRANSFER' && !paymentInfo?.configured)">{{ busy ? 'Đang đặt hàng…' : 'Xác nhận đặt hàng' }}</button></aside>
  </form>
</template>
