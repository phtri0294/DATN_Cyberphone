<script setup>
import { ref } from 'vue'
import { resetApi,errorText } from '../services/api'
const email=ref(''), token=ref(''), password=ref(''), notice=ref(''), error=ref(''), busy=ref(false)
async function request(){busy.value=true;error.value='';notice.value='';try{
  const r=await resetApi.request(email.value)
  notice.value=r.message
  if(r.demoToken){token.value=r.demoToken;notice.value+=' Token chỉ hiển thị trên máy DEV loopback.'}
}catch(e){error.value=errorText(e)}finally{busy.value=false}}
async function reset(){busy.value=true;error.value='';notice.value='';try{
  const r=await resetApi.confirm(token.value,password.value)
  notice.value=r.message;token.value='';password.value=''
}catch(e){error.value=errorText(e)}finally{busy.value=false}}
</script>
<template>
  <section class="section-heading"><h1>Quên mật khẩu</h1><p class="muted">Mã đặt lại chỉ có hiệu lực 15 phút và sử dụng một lần.</p></section>
  <div class="panel"><h2>Yêu cầu đặt lại</h2><form @submit.prevent="request"><label>Email<input type="email" v-model.trim="email" required /></label><button class="primary" :disabled="busy">Yêu cầu mã</button></form></div>
  <div class="panel"><h2>Nhập mã đã nhận</h2><form @submit.prevent="reset"><label>Mã token<input v-model.trim="token" required /></label><label>Mật khẩu mới (8–72 ký tự)<input v-model="password" type="password" minlength="8" maxlength="72" required /></label><button class="primary" :disabled="busy">Đặt lại mật khẩu</button></form></div>
  <p v-if="notice" class="success" role="status">{{ notice }}</p><p v-if="error" class="alert" role="alert">{{ error }}</p>
</template>
