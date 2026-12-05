<!-- Task: S2-09 | Sang -->

<script setup>
import {
  ref,
  computed,
  onMounted,
  watch
} from 'vue'

import { useRoute } from 'vue-router'
import { catalogApi, errorText, interactionApi, operationsApi, session } from '../services/api'
import { addToCart, selectPromotion } from '../stores/cart'

// ==================== ROUTER ====================

const route = useRoute()

// ==================== STATE ====================

const item = ref(null)
const selected = ref(null)
const loading = ref(false)
const error = ref('')
const cartMessage = ref('')
const specifications=ref([]),coupons=ref([]),gallery=ref([]),activeImage=ref(''),reviews=ref([]),rating=ref(5),comment=ref(''),reviewNotice=ref(''),favorite=ref(false)
async function loadExtras() {
  if (!item.value) return
  try { gallery.value=await operationsApi.images(item.value.id);activeImage.value=gallery.value[0]?.imageUrl||'' } catch {gallery.value=[]}
  try {reviews.value=await interactionApi.reviews(item.value.id)}catch{reviews.value=[]}
  try {specifications.value=await catalogApi.specs(item.value.id)}catch{specifications.value=[]}
  try {coupons.value=await catalogApi.discounts(item.value.id)}catch{coupons.value=[]}
  if(session.token){try{favorite.value=(await interactionApi.favorites()).some(x=>x.productId===Number(item.value.id))}catch{favorite.value=false}}
}
async function toggleFavorite(){try{
  if(!session.token){reviewNotice.value='Đăng nhập để lưu sản phẩm yêu thích';return}
  if(favorite.value) await interactionApi.removeFavorite(Number(item.value.id))
  else await interactionApi.addFavorite(Number(item.value.id))
  favorite.value=!favorite.value
 }catch(e){reviewNotice.value=errorText(e)}}
async function deleteReview(){try{await interactionApi.deleteReview(Number(item.value.id));reviewNotice.value='Đã xóa đánh giá của bạn';await loadExtras()}catch(e){reviewNotice.value=errorText(e)}}
async function sendReview(){try{await interactionApi.review(Number(item.value.id),{rating:Number(rating.value),comment:comment.value});comment.value='';reviewNotice.value='Đánh giá đã gửi, đang chờ duyệt.';await loadExtras()}catch(e){reviewNotice.value=errorText(e)}}

// ==================== SELECTED VARIANT ====================

const visibleCoupons=computed(()=>coupons.value.filter(c=>c.scope==='ORDER' || c.eligibleVariantIds?.includes(selected.value)))
function chooseCoupon(offer){selectPromotion(offer);cartMessage.value='Đã lưu mã '+offer.code+' cho giỏ hàng và thanh toán. Máy chủ sẽ kiểm tra khi đặt đơn.'}
const showRam = computed(() => !!variant.value?.ram && !['Phụ kiện','AirPods','Apple Watch'].includes(item.value?.categoryName))
const variant = computed(() =>
  item.value?.variants.find(
    v => v.id === selected.value
  )
)

// ==================== LOAD PRODUCT DETAIL ====================

async function load() {
  loading.value = true
  error.value = ''

  try {
    item.value = await catalogApi.detail(route.params.id)

    selected.value = item.value.variants[0]?.id
    await loadExtras()

  } catch (e) {
    error.value = errorText(e)

  } finally {
    loading.value = false
  }
}

// ==================== LIFECYCLE ====================

onMounted(load)

watch(() => route.params.id,load)
watch(selected,()=>{activeImage.value=gallery.value.find(x=>x.variantId===selected.value)?.imageUrl||''})

// ==================== FORMAT MONEY ====================

const money = n =>
  new Intl.NumberFormat('vi-VN', {
    style: 'currency',
    currency: 'VND'
  }).format(n || 0)

</script>

<template>

  <!-- ==================== BACK BUTTON ==================== -->

  <div class="back">

    <RouterLink to="/products">
      ← Quay lại danh sách
    </RouterLink>

  </div>

  <!-- ==================== LOADING ==================== -->

  <p
    v-if="loading"
    class="notice"
  >
    Đang tải chi tiết...
  </p>

  <!-- ==================== ERROR ==================== -->

  <p
    v-else-if="error"
    class="alert"
  >
    {{ error }}
  </p>

  <!-- ==================== PRODUCT DETAIL ==================== -->

  <section
    v-else-if="item"
    class="detail"
  >

    <!-- ==================== PRODUCT IMAGE ==================== -->

    <div class="detail-image">

      <img
        v-if="activeImage || variant?.imageUrl"
        :src="activeImage || variant.imageUrl"
        :alt="item.name"
      />

      <span v-else>iPhone</span>
      <div class="gallery-thumbs"><img v-for="im in gallery.filter(x=>x.variantId===selected)" :key="im.id" :src="im.imageUrl" :alt="item.name" @click="activeImage=im.imageUrl" /></div>

    </div>

    <!-- ==================== PRODUCT INFORMATION ==================== -->

    <div>

      <!-- CATEGORY AND BRAND -->

      <span class="eyebrow">
        {{ item.categoryName }}
        ·
        {{ item.brand || 'Apple' }}
      </span>

      <!-- PRODUCT NAME -->

      <h1>
        {{ item.name }}
      </h1>

      <!-- DESCRIPTION -->

      <p class="muted">
        {{ item.description }}
      </p>

      <!-- PRICE -->

      <h2>
        {{
          variant
            ? money(variant.price)
            : 'Liên hệ'
        }}
      </h2>

      <!-- ==================== VARIANT SELECTION ==================== -->

      <h3>
        Chọn phiên bản
      </h3>

      <div class="variants">

        <button
          v-for="v in item.variants"
          :key="v.id"
          :class="{ chosen: v.id === selected }"
          @click="selected = v.id"
        >
          {{ v.storage || 'Tiêu chuẩn' }}
          ·
          {{ v.color || 'Mặc định' }}
        </button>

      </div>

      <!-- ==================== SELECTED SKU INFORMATION ==================== -->

      <div
        v-if="variant"
        class="spec"
      >

        <p>
          Mã SKU:
          <strong>{{ variant.sku }}</strong>
        </p>

        <p v-if="showRam">
          RAM:
          {{ variant.ram }}
        </p>

        <p>
          Trạng thái tồn:
          {{ variant.availableQuantity == null ? 'Tồn kho sẽ được kiểm tra khi đặt hàng' : (variant.availableQuantity > 0 ? 'Còn hàng' : 'Liên hệ cửa hàng') }}
        </p>

        <p>
          Số lượng có thể bán:
          <strong>{{ variant.availableQuantity == null ? 'Chưa có dữ liệu tồn kho trên trang sản phẩm' : variant.availableQuantity }}</strong>
        </p>

      </div>

      <!-- Task S3-02: add selected SKU to the guest cart. -->
      <div class="purchase-actions">
        <button class="primary" :disabled="!variant || variant.availableQuantity === 0" @click="cartMessage=addToCart(item,variant)?'Đã thêm vào giỏ hàng':'SKU đang hết hàng'">Thêm vào giỏ</button>
        <RouterLink class="v5-btn v5-btn-outline" to="/cart">🛒 Xem giỏ hàng</RouterLink>
        <button type="button" class="v5-btn v5-btn-favorite" @click="toggleFavorite">{{ favorite ? '♥ Đã yêu thích' : '♡ Thêm vào yêu thích' }}</button>
      </div>
      <p v-if="cartMessage" class="success" role="status">{{ cartMessage }}</p>
      <div v-if="visibleCoupons.length" class="v5-coupons"><h3>Ưu đãi đang áp dụng</h3><p class="muted">Chọn mã phù hợp tại bước thanh toán. Mỗi đơn dùng một mã.</p><div class="v5-coupon-list"><button v-for="c in visibleCoupons" :key="c.code" type="button" class="v5-coupon" @click="chooseCoupon(c)"><strong>{{ c.code }}</strong><span>{{ c.name }} · {{ c.scope==='ORDER'?'Toàn đơn':'SKU đã chọn' }}</span><small>Chọn mã cho giỏ hàng</small></button></div></div>
      <p v-if="reviewNotice" class="notice">{{ reviewNotice }}</p>

    </div>

  </section>
  <section v-if="item" class="panel v5-specs"><h2>Thông số kỹ thuật</h2><p class="muted">Thông tin demo; nhóm cập nhật thông số chính xác trước khi sử dụng thật.</p><table><tbody><tr v-for="(spec,i) in specifications" :key="i"><th scope="row">{{ spec.label }}</th><td>{{ spec.value }}</td></tr><tr v-if="variant"><th scope="row">SKU đang chọn</th><td>{{ variant.sku }}</td></tr><tr v-if="variant"><th scope="row">Màu / phiên bản</th><td>{{ variant.color || '—' }} · {{ variant.storage || 'Tiêu chuẩn' }}</td></tr><tr v-if="showRam"><th scope="row">RAM</th><td>{{ variant.ram }}</td></tr></tbody></table></section>
  <section v-if="item" class="panel"><h2>Đánh giá sản phẩm</h2>
    <form v-if="session.token" @submit.prevent="sendReview"><label>Số sao<select v-model.number="rating"><option v-for="n in 5" :key="n" :value="n">{{ n }} sao</option></select></label><label>Nội dung<textarea v-model.trim="comment" minlength="1" maxlength="2000" required /></label><button class="primary">Gửi hoặc sửa đánh giá</button><button type="button" @click="deleteReview">Xóa đánh giá của tôi</button></form>
    <p v-else>Đăng nhập để viết đánh giá.</p>
    <div v-for="r in reviews" :key="r.id" class="admin-row"><div><strong>{{ r.author }} · {{ r.rating }} ★</strong><p>{{ r.comment }}</p></div></div>
    <p v-if="!reviews.length" class="muted">Chưa có đánh giá được duyệt.</p>
  </section>
</template>
