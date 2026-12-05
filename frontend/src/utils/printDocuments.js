import { money } from '../stores/cart'
const esc=x=>String(x??'—').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]))
function openPrint(title,body,openedWindow=null){
 const w=openedWindow || window.open('','_blank')
 if(!w){alert('Trình duyệt đang chặn cửa sổ in. Hãy cho phép pop-up.');return}
 w.document.open()
 w.document.write(`<!doctype html><html lang="vi"><head><meta charset="utf-8"><title>${esc(title)}</title><style>
 body{font:14px/1.6 Arial,sans-serif;color:#142238;max-width:860px;margin:25px auto;padding:20px}
 h1{text-align:center;font-size:21px}small{color:#64748b}table{border-collapse:collapse;width:100%;margin-top:15px}
 th,td{padding:9px;border:1px solid #b8c5d4;text-align:left}th{background:#edf2f7}
 .summary{text-align:right;font-weight:bold;font-size:18px}.stamp{margin:50px 20px 0;display:flex;justify-content:space-between}
 @media print{.no-print{display:none!important}body{margin:0;padding:8px}@page{margin:15mm}}
 </style></head><body><h1>${esc(title)}</h1><p><strong>CYBERPHONE</strong> · Phiếu nghiệp vụ nội bộ, không phải hóa đơn GTGT/VAT.</p>${body}
 <div class="stamp"><div>Người lập<br><small>(Ký, ghi rõ họ tên)</small></div><div>Người nhận / Người duyệt<br><small>(Ký, ghi rõ họ tên)</small></div></div>
 <p class="no-print"><button onclick="window.print()">In hoặc Lưu thành PDF</button></p></body></html>`)
 w.document.close();w.focus()
}
export function printOrderDocument(o){
 if(!o)return
 const rows=(o.lines||[]).map((x,i)=>`<tr><td>${i+1}</td><td>${esc(x.productName)}<br><small>${esc(x.sku)}</small></td><td>${esc(x.quantity)}</td><td>${money(x.lineTotal)}</td></tr>`).join('')
 openPrint(`PHIẾU XÁC NHẬN ĐƠN HÀNG #${o.id}`,`<p><b>Người nhận:</b> ${esc(o.contactName)} · ${esc(o.phone)}<br><b>Địa chỉ:</b> ${esc(o.address)}<br><b>Nhận hàng:</b> ${esc(o.fulfillment)}<br><b>Trạng thái:</b> ${esc(o.status)} / ${esc(o.paymentStatus)}<br><b>Phương thức:</b> ${esc(o.paymentMethod)}</p>
 <table><thead><tr><th>STT</th><th>Sản phẩm / SKU</th><th>SL</th><th>Thành tiền</th></tr></thead><tbody>${rows}</tbody></table>
 <p><b>Phí vận chuyển:</b> ${money(o.shippingFee)} · <b>Giảm giá:</b> ${money(o.discount)}</p><p class="summary">Tổng thanh toán: ${money(o.total)}</p>
 <p><small>Phiếu này dùng xác nhận đặt hàng/giao nhận, không thay thế chứng từ thuế hoặc biên lai ngân hàng.</small></p>`)
}
export function printWarehouseVoucher(v,type,openedWindow=null){
 if(!v)return
 const lines=(v.lines||[]).map((x,i)=>`<tr><td>${i+1}</td><td>${esc(x.sku)}</td><td>${esc(x.quantity)}</td><td>${money(x.unitCost)}</td><td>${money(x.lineTotal)}</td></tr>`).join('')
 openPrint(`PHIẾU ${type} #${v.id}`,`<p><b>Mã phiếu:</b> #${esc(v.id)}<br><b>Ngày lập:</b> ${esc(v.createdAt)}<br><b>Trạng thái:</b> ${esc(v.status)}<br><b>Nhà cung cấp / Đơn liên quan:</b> ${esc(v.supplierName|| (v.orderId?'Đơn #'+v.orderId:'Xuất thủ công'))}</p><table><thead><tr><th>STT</th><th>SKU</th><th>Số lượng</th><th>Giá vốn</th><th>Thành tiền</th></tr></thead><tbody>${lines}</tbody></table>
 <p class="summary">Tổng giá trị ghi nhận: ${money(v.total)}</p><p><small>Phiếu DRAFT không xác nhận đã nhập/xuất. Đối chiếu nội dung với dữ liệu hệ thống trước khi ký.</small></p>`,openedWindow)
}
