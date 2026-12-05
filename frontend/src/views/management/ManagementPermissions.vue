<script setup>
import { ref,computed,onMounted,watch } from 'vue'
import TablePagination from '../../components/TablePagination.vue'
import ManagementTableToolbar from '../../components/ManagementTableToolbar.vue'
import { operationsApi,syncPermissions,errorText } from '../../services/api'
const page=ref(1),pageSize=ref(10)
const roles=ref([]),permissions=ref([]),baseline=ref({}),draft=ref({}),search=ref(''),moduleFilter=ref(''),roleFilter=ref(''),busy=ref(false),error=ref(''),message=ref('')
const key=(r,p)=>`${r}:${p}`
const changed=computed(()=>Object.keys(draft.value).filter(k=>draft.value[k]!==baseline.value[k]))
const moduleOptions=computed(()=>[...new Set(permissions.value.map(p=>p.module))].sort())
const visibleRoles=computed(()=>roleFilter.value?roles.value.filter(r=>String(r.id)===roleFilter.value):roles.value)
const filtered=computed(()=>permissions.value.filter(p=>(!moduleFilter.value||p.module===moduleFilter.value) && `${p.code} ${p.name} ${p.module}`.toLowerCase().includes(search.value.toLowerCase())))
const paged=computed(()=>filtered.value.slice((page.value-1)*pageSize.value,page.value*pageSize.value))
watch([search,moduleFilter,roleFilter,pageSize],()=>page.value=1)
const groups=computed(()=>{const g={};for(const p of paged.value)(g[p.module]??=[]).push(p);return Object.entries(g)})
async function load(){busy.value=true;error.value='';message.value='';try{
  const m=await operationsApi.matrix();roles.value=m.roles;permissions.value=m.permissions
  const all=await Promise.all(roles.value.map(r=>operationsApi.grants(r.id)))
  const matrix={};roles.value.forEach((r,i)=>all[i].forEach(p=>{matrix[key(r.id,p.id)]=!!p.granted}))
  baseline.value={...matrix};draft.value={...matrix}
 }catch(e){error.value=errorText(e)}finally{busy.value=false}}
function reset(){draft.value={...baseline.value};message.value='Đã bỏ các thay đổi chưa lưu'}
async function save(){if(!changed.value.length||busy.value)return
 if(!confirm(`Lưu ${changed.value.length} thay đổi quyền cho các vai trò?`))return
 busy.value=true;error.value='';message.value=''
  try {const changes=changed.value.map(k=>{const [r,...permission]=k.split(':');return {roleId:Number(r),permissionId:permission.join(':'),granted:draft.value[k]}})
   await operationsApi.grantBatch(changes);await syncPermissions();await load();message.value='Đã lưu quyền. Những người dùng liên quan sẽ có quyền mới trong yêu cầu API tiếp theo.'
 }catch(e){error.value=errorText(e)}finally{busy.value=false}}
onMounted(load)
</script>
<template>
<section class="mg-page-head"><div><span class="mg-kicker">ACTOR · PERMISSION</span><h1>Ma trận phân quyền</h1><p>Quyền được lưu trong backend và kiểm tra trên mỗi yêu cầu được bảo vệ.</p></div><div class="mg-actions"><button @click="reset" :disabled="busy||!changed.length">Hoàn tác</button><button class="primary" @click="save" :disabled="busy||!changed.length">Lưu thay đổi ({{ changed.length }})</button></div></section>
<div class="panel"><ManagementTableToolbar v-model:search="search" v-model:filter-one="moduleFilter" v-model:filter-two="roleFilter" placeholder="Tìm quyền, mã, nghiệp vụ..." filter-one-label="Nhóm chức năng" filter-two-label="Vai trò" :filter-one-options="moduleOptions" :filter-two-options="roles.map(r=>({value:String(r.id),label:r.name}))" :busy="busy" @refresh="load" />
<p v-if="error" class="alert" role="alert">{{ error }}</p><p v-if="message" class="success">{{ message }}</p><div v-if="busy">Đang tải dữ liệu...</div>
<div v-else class="mg-matrix-scroll"><table class="mg-matrix"><thead><tr><th>Nhóm / Chức năng</th><th v-for="r in visibleRoles" :key="r.id">{{ r.name }}</th></tr></thead>
<tbody v-for="[module,items] in groups" :key="module"><tr class="mg-matrix-group"><td :colspan="visibleRoles.length+1">{{ module }}</td></tr><tr v-for="p in items" :key="p.id"><td><strong>{{ p.name }}</strong><small>{{ p.code }}</small></td><td v-for="r in visibleRoles" :key="r.id"><input type="checkbox" :aria-label="r.name+' - '+p.name" v-model="draft[key(r.id,p.id)]" :disabled="r.code==='ADMIN'&&p.code==='PERMISSION_MANAGE'" :class="{dirty:draft[key(r.id,p.id)]!==baseline[key(r.id,p.id)]}" /></td></tr></tbody></table></div><TablePagination v-model:page="page" v-model:page-size="pageSize" :total="filtered.length" />
<p v-if="!filtered.length" class="muted">Không có quyền phù hợp.</p></div>
</template>
