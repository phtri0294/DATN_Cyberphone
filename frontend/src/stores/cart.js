// Task: S3-01/S3-02 | Owner roadmap: Gia/Sang | AI-assisted continuation.
// Browser cart is only a preview. Prices/stock are always rechecked by backend.
import { reactive, watch, computed } from 'vue'
const KEY = 'cyberphone_guest_cart_v1'
function restore() {
  try {
    const items = JSON.parse(localStorage.getItem(KEY) || '[]')
    return Array.isArray(items)
      ? items.filter(x => Number.isInteger(x.variantId) && x.variantId > 0 && Number.isInteger(x.quantity) && x.quantity > 0)
        .map(x => ({ ...x, quantity: Math.min(20, x.quantity) })).slice(0, 40)
      : []
  } catch { return [] }
}
function restorePromotion(){try{return JSON.parse(localStorage.getItem('cyberphone_selected_discount_v8')||'null')||{code:'',name:''}}catch{return {code:'',name:''}}}
export const promotion=reactive(restorePromotion())
watch(promotion,x=>localStorage.setItem('cyberphone_selected_discount_v8',JSON.stringify(x)),{deep:true})
export function selectPromotion(offer){
  Object.assign(promotion,{code:String(offer.code||'').toUpperCase(),name:offer.name||'',scope:offer.scope||'ORDER',discountType:offer.discountType||'AMOUNT',value:Number(offer.value)||0,maxAmount:offer.maxAmount==null?null:Number(offer.maxAmount),eligibleVariantIds:offer.eligibleVariantIds||[]})
}
export function clearPromotion(){Object.assign(promotion,{code:'',name:'',scope:'ORDER',discountType:'AMOUNT',value:0,maxAmount:null,eligibleVariantIds:[]})}
export const cart = reactive({ items: restore() })
export const estimatedPromotion=computed(()=>{
  if(!promotion.code)return 0
  const amount=cart.items.reduce((sum,x)=>sum+((promotion.scope==='ORDER'||(Array.isArray(promotion.eligibleVariantIds)&&promotion.eligibleVariantIds.includes(x.variantId)))?Number(x.price)*Number(x.quantity):0),0)
  const raw=promotion.discountType==='PERCENT'?amount*Number(promotion.value)/100:Number(promotion.value)
  return Math.max(0,Math.min(amount,promotion.maxAmount==null?Infinity:Number(promotion.maxAmount),raw))
})
watch(() => cart.items, items => localStorage.setItem(KEY, JSON.stringify(items)), { deep: true })
export function addToCart(product, variant, qty = 1) {
  if (!variant?.id || (variant.availableQuantity != null && variant.availableQuantity < 1)) return false
  const quantity = Math.min(20, Math.max(1, Number(qty) || 1))
  const existing = cart.items.find(x => x.variantId === variant.id)
  if (existing) existing.quantity = Math.min(20, existing.quantity + quantity)
  else cart.items.push({
    variantId: variant.id, sku: variant.sku,
    name: product.name, price: variant.price, imageUrl: variant.imageUrl,
    description: [variant.storage, variant.color].filter(Boolean).join(' · '),
    quantity
  })
  return true
}
export function removeFromCart(id) { cart.items = cart.items.filter(x => x.variantId !== id) }
export function clearCart() { cart.items = []; clearPromotion() }
export function money(value) { return new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(Number(value) || 0) }
