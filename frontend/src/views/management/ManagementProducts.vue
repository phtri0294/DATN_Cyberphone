<script setup>
import { ref, reactive, computed, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { adminApi, errorText, hasPermission } from '../../services/api'
import { money } from '../../stores/cart'
import ManagementTableToolbar from '../../components/ManagementTableToolbar.vue'
import TablePagination from '../../components/TablePagination.vue'
import StatusTag from '../../components/StatusTag.vue'

const route=useRoute(), router=useRouter()
const products=ref([]),categories=ref([]),error=ref(''),notice=ref(''),busy=ref(false),loading=ref(false),search=ref(''),stateFilter=ref(''),categoryFilter=ref('')
const page=ref(1),pageSize=ref(10)
const form=reactive({categoryId:'',name:'',brand:'Apple',description:'',active:true})
const skuForm=reactive({sku:'',color:'',storage:'',ram:'',price:0,imageUrl:'',status:'ACTIVE'})
const isSku=computed(()=>route.path.includes('/variants/'))
const isEditing=computed(()=>!!route.params.id && route.params.id!=='new')
const isForm=computed(()=>route.path.endsWith('/new') || route.path.endsWith('/edit'))
const editedProduct=computed(()=>products.value.find(p=>p.id===Number(route.params.id)))
const skuId=computed(()=>route.params.variantId)
const filtered=computed(()=>products.value.filter(p=>`${p.name} ${p.brand} ${p.id} ${(p.variants||[]).map(v=>v.sku).join(' ')}`.toLowerCase().includes(search.value.toLowerCase())&&(!stateFilter.value||(stateFilter.value==='ACTIVE'?p.active:!p.active))&&(!categoryFilter.value||String(p.categoryId)===categoryFilter.value)))

const paged=computed(()=>filtered.value.slice((page.value-1)*pageSize.value,page.value*pageSize.value))
watch([search,stateFilter,categoryFilter,pageSize],()=>page.value=1)
function clearForm(){Object.assign(form,{categoryId:'',name:'',brand:'Apple',description:'',active:true})
  Object.assign(skuForm,{sku:'',color:'',storage:'',ram:'',price:0,imageUrl:'',status:'ACTIVE'})}
async function load(){loading.value=true;error.value=''
  try{[products.value,categories.value]=await Promise.all([adminApi.products(),adminApi.categories()]);applyForm()}
  catch(e){error.value=errorText(e)}finally{loading.value=false}}
function applyForm(){clearForm()
  if(!isEditing.value)return
  const product=editedProduct.value
  if(!product){error.value='Không tìm thấy sản phẩm';return}
  Object.assign(form,{categoryId:product.categoryId,name:product.name,brand:product.brand||'',description:product.description||'',active:product.active})
  if(isSku.value && skuId.value && skuId.value!=='new'){
    const sku=product.variants?.find(x=>x.id===Number(skuId.value))
    if(!sku){error.value='Không tìm thấy SKU';return}
    Object.assign(skuForm,{sku:sku.sku,color:sku.color||'',storage:sku.storage||'',ram:sku.ram||'',price:sku.price,imageUrl:sku.imageUrl||'',status:sku.status})
  }
}
async function save(){if(busy.value)return;busy.value=true;error.value='';notice.value=''
  try{
    if(isSku.value){
      const data={...skuForm,price:Number(skuForm.price),imageUrl:skuForm.imageUrl||null}
      if(skuId.value && skuId.value!=='new') await adminApi.updateVariant(Number(skuId.value),data)
      else await adminApi.addVariant(Number(route.params.id),data)
    } else {
      const data={...form,categoryId:Number(form.categoryId)}
      if(isEditing.value)await adminApi.updateProduct(Number(route.params.id),data)
      else await adminApi.addProduct(data)
    }
    await router.push('/management/products'); await load();notice.value='Đã lưu thông tin thành công'
  }catch(e){error.value=errorText(e)}finally{busy.value=false}}
async function visibility(row,active,isVariant=false){
  if(!confirm(`${active?'Hiện lại':'Ẩn'} ${isVariant?'SKU':'sản phẩm'} ${row.sku||row.name}? ${active?'':'Dữ liệu đơn hàng cũ vẫn được giữ.'}`))return
  busy.value=true;error.value='';notice.value=''
  try{if(isVariant) await adminApi.variantVisibility(row.id,active)
    else await adminApi.productVisibility(row.id,active)
    await load();notice.value=active?'Đã khôi phục hiển thị':'Đã ẩn khỏi cửa hàng (không xóa dữ liệu)'
  }catch(e){error.value=errorText(e)}finally{busy.value=false}}
onMounted(load)
watch(()=>route.fullPath,()=>{applyForm()})
</script>
<template>
  <section class="mg-page-head"><div><span class="mg-kicker">CYBERPHONE · PRODUCT</span>
    <h1>{{ isSku ? (skuId && skuId!=='new'?'Cập nhật SKU':'Thêm SKU') : isForm ? (isEditing?'Cập nhật sản phẩm':'Thêm sản phẩm') : 'Danh sách sản phẩm' }}</h1>
    <p v-if="!isForm">Quản lý tập trung · Ẩn là tạm ngưng hiển thị, không phải xóa dữ liệu.</p>
    <p v-else>Dữ liệu lưu qua API và SQL Server. Không tự thay đổi số lượng tồn tại màn hình này.</p></div>
    <div class="v4-actions"><button v-if="isForm" type="button" class="v7-action v7-action-view" @click="router.push('/management/products')">← Danh sách</button></div></section>
  <p v-if="error" class="alert">{{ error }}</p><p v-if="notice" class="success">{{ notice }}</p><p v-if="loading" class="notice">Đang tải danh sách…</p>
  <section v-if="!isForm" class="panel overflow">
    <ManagementTableToolbar v-model:search="search" v-model:filter-one="stateFilter" v-model:filter-two="categoryFilter" placeholder="Tìm sản phẩm, thương hiệu, ID" filter-one-label="Hiển thị" filter-two-label="Danh mục" :filter-one-options="[{value:'ACTIVE',label:'Đang hiển thị'},{value:'HIDDEN',label:'Đã ẩn'}]" :filter-two-options="categories.map(c=>({value:String(c.id),label:c.name}))" :create-label="hasPermission('PRODUCT_CREATE')?'Thêm sản phẩm':''" @create="router.push('/management/products/new')" @refresh="load" />
    <div class="overflow"><table class="v4-table v7-operation-table v8-product-table"><thead><tr>
      <th>STT</th><th>ID</th><th>Sản phẩm</th><th>Danh mục</th><th>Phiên bản / SKU</th><th>Giá bán</th><th>Khả dụng</th><th>Hiển thị</th><th>Thao tác SKU</th><th>Thao tác sản phẩm</th>
    </tr></thead><tbody>
      <template v-for="(p,i) in paged" :key="p.id">
        <tr v-for="(v,j) in (p.variants?.length?p.variants:[null])" :key="v?.id??`empty-${p.id}`">
          <td v-if="j===0" :rowspan="Math.max(1,p.variants?.length||0)">{{(page-1)*pageSize+i+1}}</td>
          <td v-if="j===0" :rowspan="Math.max(1,p.variants?.length||0)">#{{p.id}}</td>
          <td v-if="j===0" :rowspan="Math.max(1,p.variants?.length||0)"><strong>{{p.name}}</strong><small>{{p.brand}}</small></td>
          <td v-if="j===0" :rowspan="Math.max(1,p.variants?.length||0)">{{p.categoryName}}</td>
          <td><code v-if="v">{{v.sku}}</code><small v-else>Chưa có SKU</small><div v-if="v"><StatusTag :value="v.status"/></div></td>
          <td>{{v?money(v.price):'—'}}</td><td>{{v?.availableQuantity??'—'}}</td>
          <td v-if="j===0" :rowspan="Math.max(1,p.variants?.length||0)"><span :class="['v7-tag',p.active?'v7-tag-success':'v7-tag-danger']">{{p.active?'Đang hiện':'Đã ẩn'}}</span></td>
          <td><div v-if="v" class="v7-action-set"><button v-if="hasPermission('PRODUCT_UPDATE')" class="v7-action v7-action-edit" @click="router.push(`/management/products/${p.id}/variants/${v.id}/edit`)">Sửa</button>
          <button v-if="hasPermission('PRODUCT_UPDATE')" :class="['v7-action',v.status==='ACTIVE'?'v7-action-hide':'v7-action-show']" :disabled="busy" @click="visibility(v,v.status!=='ACTIVE',true)">{{v.status==='ACTIVE'?'Ẩn':'Hiện lại'}}</button></div></td>
          <td v-if="j===0" :rowspan="Math.max(1,p.variants?.length||0)"><div class="v7-action-set"><button v-if="hasPermission('PRODUCT_UPDATE')" class="v7-action v7-action-edit" @click="router.push(`/management/products/${p.id}/edit`)">Sửa SP</button><button v-if="hasPermission('PRODUCT_CREATE')" class="v7-action v7-action-create" @click="router.push(`/management/products/${p.id}/variants/new`)">+ SKU</button><button v-if="hasPermission('PRODUCT_UPDATE')" :class="['v7-action',p.active?'v7-action-hide':'v7-action-show']" @click="visibility(p,!p.active)">{{p.active?'Ẩn SP':'Hiện SP'}}</button></div></td>
        </tr>
      </template>
    </tbody></table></div>
    <TablePagination v-model:page="page" v-model:page-size="pageSize" :total="filtered.length" />
    <p v-if="!filtered.length" class="notice">Chưa có sản phẩm phù hợp.</p>
  </section>
  <section v-else class="panel v4-editor">
    <h2>{{ isSku?'Thông tin phiên bản SKU':'Thông tin sản phẩm' }}</h2>
    <form v-if="isSku" class="admin-form" @submit.prevent="save">
      <label>SKU<input v-model.trim="skuForm.sku" maxlength="100" required/></label>
      <label>Màu sắc<input v-model.trim="skuForm.color" maxlength="100"/></label>
      <label>Bộ nhớ<input v-model.trim="skuForm.storage" maxlength="50"/></label>
      <label>RAM<input v-model.trim="skuForm.ram" maxlength="50"/></label>
      <label>Giá bán (VND)<input v-model.number="skuForm.price" type="number" min="0" step="1" required/></label>
      <label>Ảnh URL<input v-model.trim="skuForm.imageUrl" maxlength="1000" placeholder="/demo/iphone-16.svg hoặc HTTPS"/></label>
      <label>Trạng thái<select v-model="skuForm.status"><option value="ACTIVE">Đang bán</option><option value="HIDDEN">Đã ẩn</option></select></label>
      <div class="v7-action-set"><button class="v7-action v7-action-create" :disabled="busy">Lưu SKU</button><button type="button" @click="router.push('/management/products')">Hủy thao tác</button></div>
    </form>
    <form v-else class="admin-form" @submit.prevent="save">
      <label>Danh mục<select v-model="form.categoryId" required><option disabled value="">Chọn danh mục</option><option v-for="c in categories" :key="c.id" :value="c.id">{{ c.name }}</option></select></label>
      <label>Tên sản phẩm<input v-model.trim="form.name" maxlength="200" required/></label>
      <label>Thương hiệu<input v-model.trim="form.brand" maxlength="100"/></label>
      <label>Mô tả<textarea v-model.trim="form.description" rows="4" maxlength="4000"/></label>
      <label class="check"><input v-model="form.active" type="checkbox"/> Hiển thị trên cửa hàng</label>
      <div class="v7-action-set"><button class="v7-action v7-action-create" :disabled="busy">Lưu sản phẩm</button><button type="button" @click="router.push('/management/products')">Hủy thao tác</button></div>
    </form>
  </section>
</template>
