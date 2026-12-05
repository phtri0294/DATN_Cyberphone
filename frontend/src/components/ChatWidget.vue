<script setup>
import { ref,onUnmounted } from 'vue'
import { interactionApi,errorText } from '../services/api'
const open=ref(false),id=ref(null),messages=ref([]),content=ref(''),error=ref(''),busy=ref(false)
let timer
async function refresh(){if(!id.value || !open.value)return;try{messages.value=await interactionApi.messages(id.value)}catch(e){error.value=errorText(e)}}
async function toggle(){open.value=!open.value
 if(open.value){try{id.value=(await interactionApi.startChat()).id;await refresh();timer=setInterval(refresh,8000)}catch(e){error.value=errorText(e)}}
 else if(timer)clearInterval(timer)
}
async function send(){if(!content.value.trim()||busy.value)return;busy.value=true;try{await interactionApi.send(id.value,content.value.trim());content.value='';await refresh()}catch(e){error.value=errorText(e)}finally{busy.value=false}}
onUnmounted(()=>{if(timer)clearInterval(timer)})
</script>
<template>
<div class="chat-shell">
<button class="primary chat-launch" @click="toggle">{{ open ? 'Đóng chat' : '💬 Hỗ trợ' }}</button>
<div v-if="open" class="chat-panel panel"><h3>Chat với cửa hàng</h3><p class="muted">Nhân viên hỗ trợ sẽ trả lời khi trực tuyến.</p>
<div class="chat-messages"><p v-for="m in messages" :key="m.id" class="chat-message"><strong>{{ m.sender }}:</strong> {{ m.content }}</p><p v-if="!messages.length" class="muted">Bắt đầu bằng lời chào nhé!</p></div>
<form @submit.prevent="send"><input v-model="content" maxlength="2000" placeholder="Nhập tin nhắn..." required/><button class="primary" :disabled="busy">Gửi</button></form><p v-if="error" class="alert">{{ error }}</p></div>
</div>
</template>
