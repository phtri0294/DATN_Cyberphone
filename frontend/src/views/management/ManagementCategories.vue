<script setup>
import {ref,reactive,onMounted,watch,computed} from 'vue'
import {useRoute,useRouter} from 'vue-router'
import {adminApi,errorText,hasPermission} from '../../services/api'
import ManagementTableToolbar from '../../components/ManagementTableToolbar.vue'
import TablePagination from '../../components/TablePagination.vue'
const route=useRoute(),router=useRouter()
const items=ref([]),form=reactive({name:'',description:'',active:true}),busy=ref(false),error=ref(''),notice=ref(''),search=ref(''),visibilityFilter=ref(''),descriptionFilter=ref('')
const page=ref(1),pageSize=ref(10)
const isForm=computed(()=>route.path.endsWith('/new')||route.path.endsWith('/edit'))
const editId=computed(()=>route.params.id?Number(route.params.id):null)
const filtered=computed(()=>items.value.filter(c=>`${c.name} ${c.description||''} ${c.id}`.toLowerCase().includes(search.value.toLowerCase())&&(!visibilityFilter.value||(visibilityFilter.value==='ACTIVE'?c.active:!c.active))&&(!descriptionFilter.value||(descriptionFilter.value==='HAS'?!!c.description:!c.description))))
const paged=computed(()=>filtered.value.slice((page.value-1)*pageSize.value,page.value*pageSize.value))
watch([search,visibilityFilter,descriptionFilter,pageSize],()=>page.value=1)
async function load(){error.value='';try{items.value=await adminApi.categories();applyForm()}catch(e){error.value=errorText(e)}}
function applyForm(){const c=items.value.find(x=>x.id===editId.value);Object.assign(form,{name:c?.name||'',description:c?.description||'',active:c?.active??true})}
async function save(){if(busy.value)return;busy.value=true;error.value='';try{
  if(editId.value)await adminApi.updateCategory(editId.value,{...form});else await adminApi.addCategory({...form})
  await router.push('/management/categories');await load();notice.value='Đã lưu danh mục'
}catch(e){error.value=errorText(e)}finally{busy.value=false}}
async function visibility(c){if(!confirm((c.active?'Ẩn':'Hiện lại')+' danh mục '+c.name+'?'))return
busy.value=true;error.value='';try{await adminApi.categoryVisibility(c.id,!c.active);await load();notice.value='Cập nhật hiển thị thành công'}catch(e){error.value=errorText(e)}finally{busy.value=false}}
onMounted(load)
watch(()=>route.fullPath,applyForm)
</script>
<template>
<section class="mg-page-head"><div><span class="mg-kicker">CYBERPHONE · CATEGORY</span><h1>{{isForm?(editId?'Cập nhật danh mục':'Thêm danh mục'):'Danh sách danh mục'}}</h1>
<p>Danh mục ẩn không bị xóa; có thể hiển thị lại bất cứ lúc nào.</p></div>
<div class="v4-actions"><button v-if="isForm" @click="router.push('/management/categories')">← Danh sách</button>
</div></section>
<p v-if="error" class="alert">{{error}}</p><p v-if="notice" class="success">{{notice}}</p>
<section v-if="!isForm" class="panel overflow"><ManagementTableToolbar v-model:search="search" v-model:filter-one="visibilityFilter" v-model:filter-two="descriptionFilter" placeholder="Tìm mã, tên, mô tả danh mục" filter-one-label="Hiển thị" filter-two-label="Mô tả" :filter-one-options="[{value:'ACTIVE',label:'Đang hiển thị'},{value:'HIDDEN',label:'Đã ẩn'}]" :filter-two-options="[{value:'HAS',label:'Có mô tả'},{value:'NONE',label:'Chưa có mô tả'}]" :create-label="hasPermission('CATEGORY_CREATE')?'Thêm danh mục':''" @create="router.push('/management/categories/new')" @refresh="load"/>
<table class="v4-table"><thead><tr><th>STT</th><th>Mã</th><th>Tên danh mục</th><th>Trạng thái</th><th>Thao tác</th></tr></thead>
<tbody><tr v-for="(c,i) in paged" :key="c.id"><td>{{(page-1)*pageSize+i+1}}</td><td>#{{c.id}}</td><td><strong>{{c.name}}</strong><div class="muted">{{c.description}}</div></td>
<td><span :class="['v7-tag',c.active?'v7-tag-success':'v7-tag-danger']">{{c.active?'Đang hiện':'Đã ẩn'}}</span></td>
<td><div class="v7-action-set"><button class="v7-action v7-action-edit" v-if="hasPermission('CATEGORY_UPDATE')" @click="router.push(`/management/categories/${c.id}/edit`)">Sửa</button>
<button :class="['v7-action',c.active?'v7-action-hide':'v7-action-show']" v-if="hasPermission('CATEGORY_UPDATE')" :disabled="busy" @click="visibility(c)">{{c.active?'Ẩn':'Hiện lại'}}</button></div></td></tr></tbody></table><TablePagination v-model:page="page" v-model:page-size="pageSize" :total="filtered.length" /></section>
<section v-else class="panel v4-editor"><h2>{{editId?'Chỉnh sửa':'Tạo mới'}} danh mục</h2>
<form class="admin-form" @submit.prevent="save"><label>Tên danh mục<input v-model.trim="form.name" maxlength="150" required/></label>
<label>Mô tả<textarea v-model="form.description" maxlength="4000" rows="3"/></label>
<label class="check"><input type="checkbox" v-model="form.active"/> Cho phép hiển thị trên cửa hàng</label>
<div class="v4-actions"><button class="primary" :disabled="busy">Lưu danh mục</button><button type="button" @click="router.push('/management/categories')">Hủy thao tác</button></div></form></section>
</template>
