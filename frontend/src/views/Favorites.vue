<script setup>
import { ref,onMounted } from 'vue'
import { interactionApi,errorText } from '../services/api'
const rows=ref([]),error=ref('')
async function load(){try{rows.value=await interactionApi.favorites()}catch(e){error.value=errorText(e)}}
async function remove(id){try{await interactionApi.removeFavorite(id);await load()}catch(e){error.value=errorText(e)}}
onMounted(load)
</script>
<template>
<section class="section-heading"><h1>Sản phẩm yêu thích</h1><p class="muted">Danh sách chỉ hiển thị với tài khoản của bạn.</p></section>
<div class="panel"><p v-if="!rows.length">Chưa có sản phẩm yêu thích.</p>
<div v-for="x in rows" :key="x.productId" class="order-row"><RouterLink :to="'/products/'+x.productId">{{ x.name }} · {{ x.brand }}</RouterLink><button @click="remove(x.productId)">Bỏ yêu thích</button></div>
</div><p v-if="error" class="alert">{{ error }}</p>
</template>
