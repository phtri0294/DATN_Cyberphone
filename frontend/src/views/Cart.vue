<!-- Task: S3-02/S3-05 | Owner roadmap: Sang/Dũng | AI-assisted continuation -->
<script setup>
import { computed } from 'vue'
import { session } from '../services/api'
import { cart, removeFromCart, money, promotion, estimatedPromotion, clearPromotion } from '../stores/cart'
const subtotal = computed(() => cart.items.reduce((n,x) => n + Number(x.price)*Number(x.quantity), 0))
function setQuantity(line, event) {
  const q = Math.trunc(Number(event.target.value))
  line.quantity = Math.min(20, Math.max(1, Number.isFinite(q) ? q : 1))
}
</script>
<template>
  <section class="section-heading"><span class="eyebrow">Mua sắm</span><h1>Giỏ hàng</h1><p class="muted">Giá và tồn được kiểm tra lại ở bước xác nhận.</p></section>
  <p v-if="!cart.items.length" class="notice">Giỏ hàng trống. <RouterLink to="/products">Tiếp tục mua sắm</RouterLink>.</p>
  <div v-else class="checkout-layout">
    <div class="panel">
      <div v-for="line in cart.items" :key="line.variantId" class="cart-line">
        <div class="cart-thumb"><img v-if="line.imageUrl" :src="line.imageUrl" :alt="line.name" /><span v-else>iPhone</span></div>
        <div class="cart-description"><h3>{{ line.name }}</h3><p class="muted">{{ line.description }} · SKU {{ line.sku }}</p><strong>{{ money(line.price) }}</strong></div>
        <div class="cart-quantity"><label>Số lượng<input type="number" min="1" max="20" :value="line.quantity" @change="setQuantity(line,$event)" /></label><button @click="removeFromCart(line.variantId)">Xóa</button></div>
      </div>
    </div>
    <aside class="panel"><h2>Tóm tắt</h2><p>{{ cart.items.length }} SKU</p><p>Tạm tính <strong>{{ money(subtotal) }}</strong></p><div v-if="promotion.code" class="v8-cart-coupon"><span>Ưu đãi: <strong>{{promotion.code}}</strong><small>{{promotion.name||'Mã giảm giá đã chọn'}}</small></span><button type="button" @click="clearPromotion">Bỏ mã</button></div>
      <p v-if="promotion.code">Giảm dự kiến: <strong>− {{money(estimatedPromotion)}}</strong></p>
      <p v-if="promotion.code"><strong>Sau ưu đãi (chưa tính vận chuyển): {{money(Math.max(0,subtotal-estimatedPromotion))}}</strong></p>
      <p class="muted">Giá và điều kiện ưu đãi cuối cùng do máy chủ xác nhận.</p>
      <RouterLink class="primary action-link" :to="session.token?'/checkout':'/checkout-account'">Tiến hành đặt hàng</RouterLink></aside>
  </div>
</template>
