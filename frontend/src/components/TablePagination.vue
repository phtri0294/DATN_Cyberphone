<script setup>
import {computed,ref,watch} from 'vue'
const props=defineProps({page:{type:Number,default:1},pageSize:{type:Number,default:10},total:{type:Number,default:0}})
const emit=defineEmits(['update:page','update:pageSize'])
const pages=computed(()=>Math.max(1,Math.ceil(props.total/props.pageSize)))
const destination=ref(props.page)
watch(()=>props.page,v=>destination.value=v)
watch(pages,n=>{if(props.page>n)emit('update:page',n)})
function go(v){const n=Number(v);if(Number.isInteger(n)&&n>=1&&n<=pages.value)emit('update:page',n);else destination.value=props.page}
</script>
<template>
<nav v-if="total>0" class="v8-pagination" aria-label="Phân trang danh sách">
  <div class="v8-pagination-count">{{total}} mục · {{(page-1)*pageSize+1}}–{{Math.min(page*pageSize,total)}}</div>
  <label>Hiển thị <select :value="pageSize" @change="emit('update:pageSize',Number($event.target.value));emit('update:page',1)"><option :value="10">10 hàng</option><option :value="15">15 hàng</option></select></label>
  <button type="button" class="v7-action v7-action-view" :disabled="page<=1" @click="go(page-1)">← Trước</button>
  <label>Trang <input type="number" :min="1" :max="pages" v-model.number="destination" @change="go(destination)" @keyup.enter="go(destination)" aria-label="Nhảy đến trang"/> / {{pages}}</label>
  <button type="button" class="v7-action v7-action-view" :disabled="page>=pages" @click="go(page+1)">Sau →</button>
</nav>
</template>
