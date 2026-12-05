<script setup>
import { computed } from 'vue'
const props=defineProps({value:{type:[String,Number,Boolean],default:''},kind:{type:String,default:'state'}})
const labels={
  PENDING:'Chờ xác nhận',CONFIRMED:'Đã xác nhận',PREPARING:'Đang chuẩn bị',SHIPPED:'Đang giao',
  PICKUP_READY:'Chờ nhận tại quầy',COMPLETED:'Hoàn tất',CANCELLED:'Đã hủy',
  PAID:'Đã thanh toán',UNPAID:'Chưa thanh toán',DRAFT:'Bản nháp',ACTIVE:'Đang hoạt động',
  HIDDEN:'Đã ẩn',IN_STOCK:'Trong kho',ISSUED:'Đã xuất',SOLD:'Đã bán',
  APPROVED:'Đã duyệt',OPEN:'Đang mở',CLOSED:'Đã đóng',DELIVERY:'Giao hàng',PICKUP:'Tại quầy',
  COD:'Thanh toán COD',BANK_TRANSFER:'Chuyển khoản QR',MATCH:'Khớp',MISMATCH:'Chênh lệch'
}
const text=computed(()=>labels[String(props.value)]||String(props.value??'—'))
const tone=computed(()=>{
 const v=String(props.value)
 if(['COMPLETED','PAID','CONFIRMED','ACTIVE','APPROVED','MATCH','IN_STOCK'].includes(v))return 'success'
 if(['CANCELLED','HIDDEN','CLOSED','MISMATCH','LOCKED'].includes(v))return 'danger'
 if(['PENDING','UNPAID','DRAFT','PREPARING','PICKUP_READY'].includes(v))return 'warning'
 return 'info'
})
</script>
<template><span :class="['v7-tag','v7-tag-'+tone]" :title="String(value)">{{text}}</span></template>
