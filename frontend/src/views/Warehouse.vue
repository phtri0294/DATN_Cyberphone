<!-- Task: S4-03/S4-05/S5-05 | Owner roadmap: Gia/Dũng | AI-assisted continuation -->
<script setup>
import { ref,reactive,onMounted,computed,watch } from 'vue'
import { useRoute,useRouter } from 'vue-router'
const route=useRoute(),router=useRouter()
import { warehouseApi,errorText,operationsApi,hasPermission } from '../services/api'
import { money } from '../stores/cart'
import ManagementTableToolbar from '../components/ManagementTableToolbar.vue'
import StatusTag from '../components/StatusTag.vue'
import TablePagination from '../components/TablePagination.vue'
import { printWarehouseVoucher } from '../utils/printDocuments.js'
const stock=ref([]),suppliers=ref([]),receipts=ref([]),issues=ref([]),reconcile=ref([])
const error=ref(''),success=ref(''),busy=ref(false),tab=ref('inventory'),showForm=ref(false),search=ref(''),firstFilter=ref(''),secondFilter=ref(''),sectionErrors=ref({})
const listPage=ref(1),listSize=ref(10)
const supplier=reactive({name:'',phone:'',address:'',email:''})
const receipt=reactive({supplierId:'',items:[{variantId:'',quantity:1,unitCost:0}]})
const issue=reactive({items:[{variantId:'',quantity:1,unitCost:0}]})
const selectedVariant=ref(''),registeredDevices=ref([]),allDevices=ref([]),showDeviceForm=ref(false),imei=ref(''),serialNumber=ref('')
function openForm(section){showForm.value=true;router.push({path:'/management/warehouse',query:{tab:section,action:'new'}})}
function closeForm(){showForm.value=false;router.push({path:'/management/warehouse',query:{tab:tab.value}})}
async function loadAllDevices(){try{allDevices.value=await operationsApi.allDevices()}catch(e){error.value=errorText(e)}}
async function loadDevices(){error.value='';if(!selectedVariant.value)return;try{registeredDevices.value=await operationsApi.devices(Number(selectedVariant.value))}catch(e){error.value=errorText(e)}}
async function registerDevice(){try{await operationsApi.registerDevice(Number(selectedVariant.value),{imei:imei.value,serialNumber:serialNumber.value});imei.value='';serialNumber.value='';await loadDevices();await loadAllDevices();showDeviceForm.value=false;success.value='Đã ghi nhận thiết bị (không tự cộng tồn)'}catch(e){error.value=errorText(e)}}
const mismatches=computed(()=>reconcile.value.filter(x=>Number(x.reservationDelta)!==0))
const sectionStatus=computed(()=>tab.value==='inventory'?['ACTIVE','HIDDEN','OUT_OF_STOCK']:
 ['receipt','issue'].includes(tab.value)?['DRAFT','CONFIRMED','CANCELLED']:
 tab.value==='devices'?['IN_STOCK','SOLD','ISSUED']:
 tab.value==='audit'?['MATCH','MISMATCH']:
 tab.value==='supplier'?['Có SĐT','Chưa có SĐT']:[])
const secondOptions=computed(()=> tab.value==='inventory'?['CÒN HÀNG','HẾT HÀNG']:
 tab.value==='receipt'?['Có nhà cung cấp','Chưa có nhà cung cấp']:
 tab.value==='issue'?['Đơn hàng','Thủ công']:
 tab.value==='devices'?['Có IMEI','Chỉ Serial']:
 tab.value==='audit'?['Còn hàng','Hết hàng']:
 tab.value==='supplier'?['Có email','Chưa có email']:[])
function searchRow(row){return Object.values(row).some(v=>v!=null&&String(v).toLowerCase().includes(search.value.toLowerCase()))}
function filterRow(row){
 if(!searchRow(row))return false
 if(firstFilter.value){
   if(tab.value==='inventory'&&firstFilter.value==='OUT_OF_STOCK'&&Number(row.availableQuantity)>0)return false
   else if(tab.value==='inventory'&&firstFilter.value!=='OUT_OF_STOCK'&&row.status!==firstFilter.value)return false
   else if(tab.value==='audit'&&firstFilter.value==='MATCH'&&Number(row.reservationDelta)!==0)return false
   else if(tab.value==='audit'&&firstFilter.value==='MISMATCH'&&Number(row.reservationDelta)===0)return false
   else if(tab.value==='supplier'&&firstFilter.value==='Có SĐT'&&!row.phone)return false
   else if(tab.value==='supplier'&&firstFilter.value==='Chưa có SĐT'&&row.phone)return false
   else if(!['inventory','audit','supplier'].includes(tab.value)&&row.status!==firstFilter.value)return false
 }
 if(secondFilter.value){
   if(tab.value==='inventory'&&secondFilter.value==='CÒN HÀNG'&&Number(row.availableQuantity)<=0)return false
   if(tab.value==='inventory'&&secondFilter.value==='HẾT HÀNG'&&Number(row.availableQuantity)>0)return false
   if(tab.value==='issue'&&secondFilter.value==='Đơn hàng'&&!row.orderId)return false
   if(tab.value==='issue'&&secondFilter.value==='Thủ công'&&row.orderId)return false
   if(tab.value==='receipt'&&secondFilter.value==='Có nhà cung cấp'&&(!row.supplierName||row.supplierName==='?'))return false
   if(tab.value==='receipt'&&secondFilter.value==='Chưa có nhà cung cấp'&&row.supplierName&&row.supplierName!=='?')return false
   if(tab.value==='supplier'&&secondFilter.value==='Có email'&&!row.email)return false
   if(tab.value==='supplier'&&secondFilter.value==='Chưa có email'&&row.email)return false
   if(tab.value==='devices'&&secondFilter.value==='Có IMEI'&&!row.imei)return false
   if(tab.value==='devices'&&secondFilter.value==='Chỉ Serial'&&row.imei)return false
   if(tab.value==='audit'&&secondFilter.value==='Còn hàng'&&Number(row.stockQuantity)<=0)return false
   if(tab.value==='audit'&&secondFilter.value==='Hết hàng'&&Number(row.stockQuantity)>0)return false
 }
 return true
}
const shownStock=computed(()=>stock.value.filter(filterRow))
const stockTotals=computed(()=>stock.value.reduce((totals,row)=>({
  physical:totals.physical+Number(row.stockQuantity||0),
  reserved:totals.reserved+Number(row.reservedQuantity||0),
  available:totals.available+Number(row.availableQuantity||0)
}),{physical:0,reserved:0,available:0}))
const shownSuppliers=computed(()=>suppliers.value.filter(filterRow))
const shownReceipts=computed(()=>receipts.value.filter(filterRow))
const shownIssues=computed(()=>issues.value.filter(filterRow))
const shownDevices=computed(()=>allDevices.value.filter(filterRow))
const shownAudit=computed(()=>reconcile.value.filter(filterRow))
const paginate=items=>items.slice((listPage.value-1)*listSize.value,listPage.value*listSize.value)
watch([search,firstFilter,secondFilter,listSize],()=>listPage.value=1)
async function load(){
  error.value='';sectionErrors.value={}
  // A single failed endpoint must NOT blank the other five warehouse pages.
  const tasks=[['inventory',warehouseApi.stock],['supplier',warehouseApi.suppliers],
      ['receipt',warehouseApi.receipts],['issue',warehouseApi.issues],['audit',warehouseApi.reconciliation]]
  const outcomes=await Promise.allSettled(tasks.map(([,fn])=>fn()))
  const targets={inventory:stock,supplier:suppliers,receipt:receipts,issue:issues,audit:reconcile}
  outcomes.forEach((result,i)=>{
    const name=tasks[i][0]
    if(result.status==='fulfilled')targets[name].value=result.value
    else{targets[name].value=[];sectionErrors.value[name]=errorText(result.reason)}
  })
}
async function run(fn,message){if(busy.value)return;error.value='';success.value='';busy.value=true;try{await fn();success.value=message;await load()}catch(e){error.value=errorText(e)}finally{busy.value=false}}
function submitReceipt(){run(async()=>{await warehouseApi.createReceipt({supplierId:Number(receipt.supplierId),items:receipt.items.map(x=>({variantId:Number(x.variantId),quantity:Number(x.quantity),unitCost:Number(x.unitCost)}))});receipt.items=[{variantId:'',quantity:1,unitCost:0}]},'Đã tạo phiếu nhập DRAFT. Cần xác nhận để cộng tồn.')}
function submitIssue(){run(async()=>{await warehouseApi.createIssue({items:issue.items.map(x=>({variantId:Number(x.variantId),quantity:Number(x.quantity),unitCost:Number(x.unitCost)}))});issue.items=[{variantId:'',quantity:1,unitCost:0}]},'Đã tạo phiếu xuất DRAFT. Cần xác nhận để trừ tồn khả dụng.')}
function addSupplier(){run(async()=>{await warehouseApi.addSupplier(supplier);supplier.name='';supplier.phone='';supplier.address='';supplier.email=''},'Đã thêm nhà cung cấp')}
async function printVoucher(id,type){
  error.value=''
  // Mở tab đồng bộ với cú click để tránh trình duyệt chặn popup sau lời gọi API bất đồng bộ.
  const printWindow=window.open('','_blank')
  if(!printWindow){error.value='Trình duyệt chặn cửa sổ in. Hãy bật pop-up cho localhost.';return}
  printWindow.document.write('<p style="font:16px sans-serif;padding:24px">Đang chuẩn bị chứng từ…</p>')
  try{
    const data=type==='NHẬP KHO'?await warehouseApi.receiptDetail(id):await warehouseApi.issueDetail(id)
    printWarehouseVoucher(data,type,printWindow)
  }catch(e){printWindow.close();error.value=errorText(e)}
}
function confirmReceipt(id){if(confirm('Xác nhận nhập kho #'+id+'?'))run(()=>warehouseApi.confirmReceipt(id),'Phiếu nhập đã được xác nhận')}
function confirmIssue(id){if(confirm('Xác nhận xuất kho #'+id+'?'))run(()=>warehouseApi.confirmIssue(id),'Phiếu xuất đã được xác nhận')}
function pickTab(value){listPage.value=1;search.value='';firstFilter.value='';secondFilter.value='';
 const valid=['inventory','audit',...(hasPermission('WAREHOUSE_MANAGE')?['receipt','issue','supplier']:[]),...(hasPermission('WAREHOUSE_MANAGE')?['devices']:[])]
 tab.value=valid.includes(value)?value:'inventory'
}
watch(()=>route.query.tab,pickTab)
watch(()=>route.query.action,v=>{showForm.value=v==='new'})
onMounted(()=>{pickTab(route.query.tab);showForm.value=route.query.action==='new';load();if(hasPermission('WAREHOUSE_MANAGE'))loadAllDevices()})
</script>
<template>
  <section class="section-heading"><span class="eyebrow">Warehouse · Quản lý kho</span><h1>Kho theo SKU</h1><p class="muted">Tồn vật lý, đã giữ cho đơn và tồn khả dụng được phân biệt rõ.</p></section>
  <div class="tabs"><button v-for="[key,label] in [['inventory','Tồn kho'],...(hasPermission('WAREHOUSE_MANAGE')?[['receipt','Nhập kho'],['issue','Xuất kho'],['supplier','Nhà cung cấp']]:[]),['audit','Đối chiếu'], ...(hasPermission('WAREHOUSE_MANAGE')?[['devices','IMEI / Serial']]:[])]" :key="key" :class="{active:tab===key}" @click="tab=key;showForm=false;router.push({path:'/management/warehouse',query:{tab:key}})">{{ label }}</button></div>
  <p v-if="error || sectionErrors[tab]" class="alert" role="alert">{{ error || sectionErrors[tab] }}</p>
  <ManagementTableToolbar v-if="!showForm" v-model:search="search" v-model:filter-one="firstFilter" v-model:filter-two="secondFilter" placeholder="Tìm theo mã, SKU, tên, chứng từ..." filter-one-label="Trạng thái" filter-two-label="Lọc bổ sung" :filter-one-options="sectionStatus" :filter-two-options="secondOptions" :create-label="['receipt','issue','supplier','devices'].includes(tab) && (tab==='devices'?hasPermission('WAREHOUSE_MANAGE'):hasPermission('WAREHOUSE_MANAGE')) ? ('Thêm '+({receipt:'phiếu nhập',issue:'phiếu xuất',supplier:'nhà cung cấp',devices:'IMEI / Serial'}[tab])):''" @create="tab==='devices'?(showDeviceForm=true):openForm(tab)" @refresh="load"/><p v-if="success" class="success">{{ success }}</p>
  <div v-if="tab==='inventory'">
    <div class="panel"><div class="flex-head"><h2>Tổng quan tồn kho</h2><span>{{ stock.length }} SKU</span></div><div class="stock-summary"><div><small>Tồn vật lý</small><strong>{{ stockTotals.physical }}</strong></div><div><small>Đã giữ cho đơn hàng</small><strong>{{ stockTotals.reserved }}</strong></div><div><small>Có thể bán / xuất</small><strong>{{ stockTotals.available }}</strong></div></div><p class="muted">Tồn vật lý là số hàng đang có trong kho. Đã giữ là số lượng dành cho đơn chưa hoàn tất. Khả dụng = tồn vật lý − đã giữ. Ví dụ: 10 − 3 = còn 7 sản phẩm để bán hoặc xuất thủ công.</p></div>
    <div class="panel overflow"><div class="flex-head"><h2>Tồn theo biến thể</h2></div><table><thead><tr><th>STT</th><th>SKU / Sản phẩm</th><th>Tồn vật lý</th><th>Đã giữ</th><th>Khả dụng</th></tr></thead><tbody><tr v-for="(v,i) in paginate(shownStock)" :key="v.id"><td>{{(listPage-1)*listSize+i+1}}</td><td><strong>{{ v.sku }}</strong><small class="muted"> · {{ v.productName }}</small></td><td>{{ v.stockQuantity }}</td><td>{{ v.reservedQuantity }}</td><td><strong>{{ v.availableQuantity }}</strong></td></tr></tbody></table><TablePagination v-model:page="listPage" v-model:page-size="listSize" :total="shownStock.length" /></div>
  </div>
  <div v-if="tab==='receipt' && !showForm" class="panel"><div class="v4-toolbar"><h2>Danh sách phiếu nhập</h2></div>
<div class="overflow"><table><thead><tr><th>STT</th><th>Phiếu nhập</th><th>Nhà cung cấp</th><th>Ngày lập</th><th>Giá trị</th><th>Trạng thái</th><th>Thao tác</th></tr></thead><tbody><tr v-for="(r,i) in paginate(shownReceipts)" :key="r.id"><td>{{(listPage-1)*listSize+i+1}}</td><td>#{{r.id}}</td><td>{{r.supplierName}}</td><td>{{r.createdAt}}</td><td>{{money(r.total)}}</td><td><StatusTag :value="r.status" /></td><td><div class="v7-action-set"><button v-if="r.status==='DRAFT' && hasPermission('WAREHOUSE_MANAGE')" class="v7-action v7-action-confirm" :disabled="busy" @click="confirmReceipt(r.id)">Xác nhận nhập</button><button type="button" class="v7-action v7-action-view" @click="printVoucher(r.id,'NHẬP KHO')">In / PDF</button></div></td></tr></tbody></table><TablePagination v-model:page="listPage" v-model:page-size="listSize" :total="shownReceipts.length" /></div>
</div><div v-if="tab==='receipt' && showForm" class="panel v4-editor"><form class="admin-form" @submit.prevent="submitReceipt"><div class="v4-toolbar"><h2>Thêm phiếu nhập</h2><button type="button" @click="closeForm">← Danh sách</button></div><label>Nhà cung cấp<select v-model="receipt.supplierId" required><option disabled value="">Chọn nhà cung cấp</option><option v-for="s in suppliers" :key="s.id" :value="s.id">{{ s.name }}</option></select></label><div v-for="(line,i) in receipt.items" :key="i" class="stock-form-line"><label>SKU<select v-model="line.variantId" required><option disabled value="">Chọn SKU</option><option v-for="v in stock" :key="v.id" :value="v.id">{{ v.sku }}</option></select></label><label>Số lượng<input v-model.number="line.quantity" type="number" min="1" required /></label><label>Giá vốn (VND)<input v-model.number="line.unitCost" type="number" min="0" step="1" required /></label><button type="button" @click="receipt.items.splice(i,1)" :disabled="receipt.items.length===1">Xóa</button></div><button type="button" @click="receipt.items.push({variantId:'',quantity:1,unitCost:0})">+ Thêm SKU</button><button class="primary" :disabled="busy">Lưu phiếu nhập DRAFT</button></form></div>
  <div v-if="tab==='issue' && !showForm" class="panel"><div class="v4-toolbar"><h2>Danh sách phiếu xuất</h2></div>
<div class="overflow"><table><thead><tr><th>STT</th><th>Phiếu xuất</th><th>Liên quan</th><th>Ngày lập</th><th>Giá trị</th><th>Trạng thái</th><th>Thao tác</th></tr></thead><tbody><tr v-for="(item,i) in paginate(shownIssues)" :key="item.id"><td>{{(listPage-1)*listSize+i+1}}</td><td>#{{item.id}}</td><td>{{item.orderId?'Đơn #'+item.orderId:'Thủ công'}}</td><td>{{item.createdAt}}</td><td>{{money(item.total)}}</td><td><StatusTag :value="item.status" /></td><td><div class="v7-action-set"><button v-if="item.status==='DRAFT' && !item.orderId && hasPermission('WAREHOUSE_MANAGE')" class="v7-action v7-action-confirm" :disabled="busy" @click="confirmIssue(item.id)">Xác nhận xuất</button><button type="button" class="v7-action v7-action-view" @click="printVoucher(item.id,'XUẤT KHO')">In / PDF</button></div></td></tr></tbody></table><TablePagination v-model:page="listPage" v-model:page-size="listSize" :total="shownIssues.length" /></div></div>
<div v-if="tab==='issue' && showForm" class="panel v4-editor"><form class="admin-form" @submit.prevent="submitIssue"><div class="v4-toolbar"><h2>Phiếu xuất thủ công</h2><button type="button" @click="closeForm">← Danh sách</button></div><p class="notice">Đơn bán hàng được xuất tự động khi nhân viên chuyển trạng thái. Phiếu này dành cho xuất kho ngoài đơn.</p><div v-for="(line,i) in issue.items" :key="i" class="stock-form-line"><label>SKU<select v-model="line.variantId" required><option disabled value="">Chọn SKU</option><option v-for="v in stock" :key="v.id" :value="v.id">{{ v.sku }} · còn {{ v.availableQuantity }}</option></select></label><label>Số lượng<input v-model.number="line.quantity" type="number" min="1" required /></label><label>Giá vốn (VND)<input v-model.number="line.unitCost" type="number" min="0" step="1" required /></label><button type="button" :disabled="issue.items.length===1" @click="issue.items.splice(i,1)">Xóa</button></div><button type="button" @click="issue.items.push({variantId:'',quantity:1,unitCost:0})">+ Thêm SKU</button><button class="primary" :disabled="busy">Lưu phiếu xuất DRAFT</button></form></div>
  <div v-if="tab==='supplier' && !showForm" class="panel"><div class="v4-toolbar"><h2>Nhà cung cấp</h2></div>
<div class="overflow"><table><thead><tr><th>STT</th><th>Mã</th><th>Nhà cung cấp</th><th>Điện thoại</th><th>Email</th><th>Địa chỉ</th></tr></thead><tbody><tr v-for="(item,i) in paginate(shownSuppliers)" :key="item.id"><td>{{(listPage-1)*listSize+i+1}}</td><td>#{{item.id}}</td><td><strong>{{item.name}}</strong></td><td>{{item.phone}}</td><td>{{item.email}}</td><td>{{item.address}}</td></tr></tbody></table><TablePagination v-model:page="listPage" v-model:page-size="listSize" :total="shownSuppliers.length" /></div></div>
<div v-if="tab==='supplier' && showForm" class="panel v4-editor"><form class="admin-form" @submit.prevent="addSupplier"><div class="v4-toolbar"><h2>Thêm nhà cung cấp</h2><button type="button" @click="closeForm">← Danh sách</button></div><label>Tên<input v-model.trim="supplier.name" required maxlength="200" /></label><label>Điện thoại<input v-model.trim="supplier.phone" maxlength="20" /></label><label>Địa chỉ<input v-model.trim="supplier.address" maxlength="500" /></label><label>Email<input v-model.trim="supplier.email" type="email" maxlength="254" /></label><button class="primary" :disabled="busy">Thêm nhà cung cấp</button></form></div>
  <div v-if="tab==='devices'" class="panel overflow"><div class="v4-toolbar"><h2>Danh sách IMEI / Serial (tối đa 500 mới nhất)</h2></div>
  <p class="muted">Thiết bị chỉ được tạo sau khi nhập kho; đăng ký IMEI không cộng tồn kho.</p>
  <table class="v4-table"><thead><tr><th>STT</th><th>ID</th><th>SKU ID</th><th>IMEI</th><th>Serial</th><th>Trạng thái</th></tr></thead>
  <tbody><tr v-for="(d,i) in paginate(shownDevices)" :key="d.id"><td>{{(listPage-1)*listSize+i+1}}</td><td>#{{d.id}}</td><td>{{d.variantId}}</td><td>{{d.imei||'—'}}</td><td>{{d.serialNumber||'—'}}</td><td><StatusTag :value="d.status" /></td></tr></tbody></table><TablePagination v-model:page="listPage" v-model:page-size="listSize" :total="shownDevices.length" />
  <form v-if="showDeviceForm" class="admin-form" @submit.prevent="registerDevice"><label>SKU<select v-model="selectedVariant" required><option value="">Chọn SKU</option><option v-for="v in stock" :key="v.id" :value="v.id">{{v.sku}} (tồn {{v.stockQuantity}})</option></select></label>
   <label>IMEI<input v-model.trim="imei" placeholder="14–16 chữ số" /></label><label>Serial Number<input v-model.trim="serialNumber" /></label><button class="primary">Lưu thiết bị</button></form></div>
  <div v-if="tab==='audit'" class="panel overflow"><h2>Đối chiếu số giữ chỗ</h2><p v-if="!sectionErrors.audit" :class="mismatches.length?'alert':'success'">{{ mismatches.length ? mismatches.length+' SKU có chênh lệch, cần kiểm tra' : 'Không phát hiện chênh lệch reservation trong dữ liệu trả về' }}</p><table><thead><tr><th>STT</th><th>SKU</th><th>Tồn</th><th>Đã giữ</th><th>Đơn còn mở</th><th>Chênh</th></tr></thead><tbody><tr v-for="(v,i) in paginate(shownAudit)" :key="v.id"><td>{{(listPage-1)*listSize+i+1}}</td><td>{{ v.sku }}</td><td>{{ v.stockQuantity }}</td><td>{{ v.reservedQuantity }}</td><td>{{ v.expectedReserved }}</td><td>{{ v.reservationDelta }}</td></tr></tbody></table><TablePagination v-model:page="listPage" v-model:page-size="listSize" :total="shownAudit.length" /></div>
</template>
