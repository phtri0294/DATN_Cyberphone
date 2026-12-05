<script setup>
import { ref,computed,onMounted,watch } from 'vue'
import TablePagination from '../../components/TablePagination.vue'
import { managementApi,hasPermission,errorText } from '../../services/api'
import { money } from '../../stores/cart'
const today=new Date().toISOString().slice(0,10)
const earlier=new Date(Date.now()-29*86400000).toISOString().slice(0,10)
const from=ref(earlier),to=ref(today),report=ref(null),busy=ref(false),exporting=ref(''),error=ref(''),notice=ref('')
const dailyPage=ref(1),dailySize=ref(10)
const pagedDaily=computed(()=>(report.value?.dailyRevenue||[]).slice((dailyPage.value-1)*dailySize.value,dailyPage.value*dailySize.value))
watch([from,to,dailySize],()=>dailyPage.value=1)
const params=computed(()=>({from:from.value,to:to.value}))
const maxRevenue=computed(()=>Math.max(1,...(report.value?.dailyRevenue||[]).map(x=>Number(x.revenue)||0)))
const chart=computed(()=>{const d=report.value?.dailyRevenue||[];if(!d.length)return '';
 const w=650,h=190,p=18;const max=maxRevenue.value
 return d.map((x,i)=>`${i?'L':'M'} ${p+(d.length===1?0:i*(w-2*p)/(d.length-1))} ${h-p-(Number(x.revenue)||0)*(h-2*p)/max}`).join(' ')})
function preset(days){to.value=today;from.value=new Date(Date.now()-(days-1)*86400000).toISOString().slice(0,10);load()}
async function load(){if(!from.value||!to.value||from.value>to.value){error.value='Ngày bắt đầu phải trước ngày kết thúc';return}busy.value=true;error.value='';try{report.value=await managementApi.report(params.value)}catch(e){error.value=errorText(e)}finally{busy.value=false}}
async function download(format){exporting.value=format;error.value='';notice.value='';try{await managementApi.export(format,params.value);notice.value=`Đã tải báo cáo .${format}` }catch(e){error.value=errorText(e)}finally{exporting.value=''}}
onMounted(load)
</script>
<template>
<section class="mg-page-head"><div><span class="mg-kicker">ANALYTICS · CYBERPHONE</span><h1>Báo cáo & thống kê</h1><p>Doanh thu đã thu theo ngày thanh toán, đơn hàng theo ngày đặt. Không tính lợi nhuận khi giá vốn chưa đủ.</p></div><div class="mg-actions"><button :disabled="!hasPermission('REPORT_EXPORT')||!!exporting" @click="download('xlsx')">↓ Excel</button><button :disabled="!hasPermission('REPORT_EXPORT')||!!exporting" @click="download('pdf')">↓ PDF</button></div></section>
<div class="panel"><div class="mg-filter-row"><button @click="preset(1)">Hôm nay</button><button @click="preset(7)">7 ngày</button><button @click="preset(30)">30 ngày</button><label>Từ ngày<input v-model="from" type="date" /></label><label>Đến ngày<input v-model="to" type="date" /></label><button class="primary" :disabled="busy" @click="load">Áp dụng</button></div></div>
<p v-if="error" class="alert">{{ error }}</p><p v-if="notice" class="success">{{ notice }}</p><p v-if="busy" class="notice">Đang tải báo cáo…</p>
<template v-if="report">
<div class="mg-kpi-grid"><div class="mg-kpi-card"><small>Tổng số đơn</small><strong>{{ report.totalOrders }}</strong></div><div class="mg-kpi-card"><small>Giá trị đơn chưa hủy</small><strong>{{ money(report.orderValue) }}</strong></div><div class="mg-kpi-card"><small>Doanh thu đã thu</small><strong>{{ money(report.paidRevenue) }}</strong></div></div>
<div class="mg-two-col"><section class="panel"><h2>Doanh thu theo ngày thanh toán</h2><div v-if="report.dailyRevenue?.length"><svg viewBox="0 0 650 200" class="mg-line-chart" role="img" aria-label="Biểu đồ doanh thu theo ngày"><line x1="18" y1="182" x2="635" y2="182" stroke="#cbd5e1"/><path :d="chart" fill="none" stroke="#dc353e" stroke-width="3" stroke-linejoin="round" stroke-linecap="round"/></svg><div class="mg-chart-caption">{{ from }} → {{ to }}</div></div><p v-else class="muted">Chưa có đơn được xác nhận thanh toán trong kỳ.</p></section>
<section class="panel"><h2>Đơn theo trạng thái</h2><div v-for="s in report.statusRows" :key="s.status" class="mg-chart-row"><span>{{ s.status }} ({{ s.orders }})</span><div class="mg-bar-track"><div class="mg-bar" :style="{width:Math.round(100*Number(s.orders)/Math.max(1,Number(report.totalOrders)))+'%'}"></div></div></div><p v-if="!report.statusRows.length" class="muted">Chưa có dữ liệu.</p></section></div>
<div class="mg-two-col"><section class="panel overflow"><h2>Sản phẩm bán chạy (đơn chưa hủy)</h2><table><thead><tr><th>Sản phẩm</th><th>SL</th><th>Giá trị</th></tr></thead><tbody><tr v-for="p in report.topProducts" :key="p.product"><td>{{ p.product }}</td><td>{{ p.quantity }}</td><td>{{ money(p.total) }}</td></tr></tbody></table><p v-if="!report.topProducts.length" class="muted">Chưa có dữ liệu.</p></section><section class="panel overflow"><h2>Chi tiết doanh thu theo ngày</h2><table><thead><tr><th>Ngày</th><th>Số đơn</th><th>Đã thu</th></tr></thead><tbody><tr v-for="r in pagedDaily" :key="r.day"><td>{{ r.day }}</td><td>{{ r.orders }}</td><td>{{ money(r.revenue) }}</td></tr></tbody></table><TablePagination v-model:page="dailyPage" v-model:page-size="dailySize" :total="report.dailyRevenue?.length||0" /></section></div>
<p class="mg-info">{{ report.definition }}</p></template>
</template>
