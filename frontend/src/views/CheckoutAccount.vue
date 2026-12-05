<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { authApi, setSession, session, errorText } from '../services/api'
import { cart } from '../stores/cart'
const router=useRouter()
const form=reactive({login:'',password:''})
const busy=ref(false),error=ref('')
if (session.token && cart.items.length) router.replace('/checkout')
async function submit(){
  if(busy.value)return
  busy.value=true;error.value=''
  try{
    const result=await authApi.quickRegister(form)
    setSession(result)
    await router.replace('/checkout')
  }catch(e){error.value=errorText(e)}finally{busy.value=false}
}
</script>
<template>
<section class="auth-page"><div class="auth-card">
  <span class="eyebrow">BƯỚC 1 / 2 · TẠO TÀI KHOẢN</span>
  <h1>Tiếp tục đặt hàng</h1>
  <p class="muted">Bạn cần đăng nhập hoặc tạo tài khoản trước khi thanh toán. Giỏ hàng vẫn được giữ nguyên.</p>
  <p v-if="!cart.items.length" class="notice">Giỏ hàng trống. <RouterLink to="/products">Chọn sản phẩm</RouterLink>.</p>
  <form v-else @submit.prevent="submit">
    <label>Tên đăng nhập hoặc email<input v-model.trim="form.login" required minlength="3" maxlength="254" autocomplete="username" placeholder="Ví dụ: minh123 hoặc minh@example.com" /></label>
    <label>Mật khẩu<input v-model="form.password" type="password" minlength="8" maxlength="72" autocomplete="new-password" required /></label>
    <p class="muted">Nếu đăng ký bằng tên đăng nhập, bạn có thể bổ sung email về sau. Tên người nhận, số điện thoại và địa chỉ sẽ nhập ở bước tiếp theo.</p>
    <p v-if="error" class="alert" role="alert">{{error}}</p>
    <button class="primary" :disabled="busy">{{busy?'Đang tạo tài khoản…':'Tạo tài khoản và tiếp tục'}}</button>
  </form>
  <p>Đã có tài khoản? <RouterLink to="/login?redirect=/checkout">Đăng nhập để tiếp tục đặt hàng</RouterLink>.</p>
  <p><RouterLink to="/cart">← Trở về giỏ hàng</RouterLink></p>
</div></section>
</template>
