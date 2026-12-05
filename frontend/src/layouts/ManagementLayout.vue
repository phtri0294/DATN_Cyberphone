<script setup>
// CyberPhone V2: shared management shell adapted from the previous team's ManagementLayout.
// Navigation is derived from live permissions, not a hard-coded actor check.
import { ref,computed,onMounted } from 'vue'
import { useRoute,useRouter } from 'vue-router'
import { session,hasPermission,syncPermissions,logout } from '../services/api'
const route=useRoute(),router=useRouter()
const expanded=ref(true)
const sections=[
 {name:'Tổng quan',items:[
  {label:'Trang chủ',icon:'◫',to:'/management/dashboard',any:['DASHBOARD_VIEW','ORDER_VIEW','WAREHOUSE_VIEW']}]},
 {name:'Bán hàng',items:[
  {label:'Đơn hàng',icon:'▤',to:'/management/orders',permission:'ORDER_VIEW'},
  {label:'Thanh toán',icon:'◉',to:'/management/payments',permission:'PAYMENT_VIEW'},
  {label:'Sản phẩm',icon:'▦',to:'/management/products',permission:'PRODUCT_VIEW'},
  {label:'Danh mục',icon:'▤',to:'/management/categories',permission:'CATEGORY_VIEW'},
  {label:'Chat hỗ trợ',icon:'☏',to:'/management/features?tab=chat',permission:'CHAT_SUPPORT'}]},
 {name:'Kho hàng',items:[
  {label:'Tồn kho',icon:'▣',to:'/management/warehouse',permission:'WAREHOUSE_VIEW'},
  {label:'Nhập kho',icon:'↙',to:'/management/warehouse?tab=receipt',all:['WAREHOUSE_VIEW','WAREHOUSE_MANAGE']},
  {label:'Xuất kho',icon:'↗',to:'/management/warehouse?tab=issue',all:['WAREHOUSE_VIEW','WAREHOUSE_MANAGE']},
  {label:'Nhà cung cấp',icon:'♧',to:'/management/warehouse?tab=supplier',permission:'WAREHOUSE_VIEW'},
  {label:'IMEI / Serial',icon:'⌗',to:'/management/warehouse?tab=devices',all:['WAREHOUSE_VIEW','WAREHOUSE_MANAGE']},
  {label:'Đối chiếu tồn',icon:'≋',to:'/management/warehouse?tab=audit',permission:'WAREHOUSE_VIEW'}]},
 {name:'Quản lý',items:[
  {label:'Quản lý người dùng',icon:'♙',to:'/management/customers',permission:'CUSTOMER_VIEW'},
  {label:'Mã giảm giá',icon:'%',to:'/management/features?tab=discounts',permission:'DISCOUNT_MANAGE'},
  {label:'Duyệt đánh giá',icon:'☆',to:'/management/features?tab=reviews',permission:'REVIEW_MODERATE'},
  {label:'Yêu thích',icon:'♡',to:'/management/features?tab=favorites',permission:'FAVORITE_STATS'},
  {label:'Ảnh sản phẩm',icon:'▧',to:'/management/features?tab=images',permission:'IMAGE_MANAGE'},
  {label:'Báo cáo & biểu đồ',icon:'▥',to:'/management/reports',permission:'REPORT_VIEW'}]},
 {name:'Quản trị hệ thống',items:[
  {label:'Tài khoản',icon:'♙',to:'/management/features?tab=users',permission:'USER_MANAGE'},
  {label:'Ma trận phân quyền',icon:'⊞',to:'/management/permissions',permission:'PERMISSION_MANAGE'}]}
]
const visible=computed(()=>sections.map(s=>({...s,items:s.items.filter(i=>i.permission?hasPermission(i.permission):i.all?i.all.every(hasPermission):i.any.some(hasPermission))})).filter(s=>s.items.length))
function activeItem(item){
  const [path,search]=item.to.split('?')
  if(route.path!==path && !(route.path.startsWith(path+'/') && !search))return false
  if(search){const tab=new URLSearchParams(search).get('tab');return route.query.tab===tab}
  return !route.query.tab
}
const pageTitle=computed(()=>visible.value.flatMap(s=>s.items).find(activeItem)?.label || visible.value.flatMap(s=>s.items).find(i=>route.path===i.to.split('?')[0]||route.path.startsWith(i.to.split('?')[0]+'/'))?.label || 'Hệ thống quản lý')
const actor=computed(()=>session.user?.roles?.join(' · ')||'')
function signout(){logout();router.push('/login')}
onMounted(async()=>{try{await syncPermissions()}catch{} })
</script>
<template>
<div class="management-shell">
  <header class="management-header">
    <div class="mg-brand"><RouterLink to="/products">CYBER<span>PHONE</span></RouterLink><small>HỆ THỐNG QUẢN LÝ</small></div>
    <button type="button" class="mg-toggle" @click="expanded=!expanded" aria-label="Thu gọn menu">☰</button>
    <div class="mg-title">{{ pageTitle }}</div>
    <div class="mg-top-actions"><span class="mg-actor">{{ actor }}</span><RouterLink to="/products">↗ Cửa hàng</RouterLink><button @click="signout">Đăng xuất</button></div>
  </header>
  <div class="management-body">
    <aside :class="['management-sidebar',{collapsed:!expanded}]" aria-label="Menu quản lý">
      <div class="mg-profile"><div class="mg-avatar">{{ (session.user?.fullName || session.user?.username || 'N').slice(0,1).toUpperCase() }}</div>
      <div v-if="expanded"><strong>{{ session.user?.fullName || session.user?.username }}</strong><small>{{ actor }}</small></div></div>
      <nav v-for="group in visible" :key="group.name" class="mg-nav-group">
        <div v-if="expanded" class="mg-nav-heading">{{ group.name }}</div>
        <RouterLink v-for="item in group.items" :key="item.to" :to="item.to" :title="item.label" :class="['mg-link',{selected:activeItem(item)}]">
          <span class="mg-link-icon">{{ item.icon }}</span><span v-if="expanded">{{ item.label }}</span>
        </RouterLink>
      </nav>
      <div v-if="expanded" class="mg-sidebar-foot">CyberPhone · Java 6 · 6 Sprint</div>
    </aside>
    <section class="management-content"><div class="mg-breadcrumb">Hệ thống quản lý <span>›</span> {{ pageTitle }}</div><RouterView /></section>
  </div>
</div>
</template>
