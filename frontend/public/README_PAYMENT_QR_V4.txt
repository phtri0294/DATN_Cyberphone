CyberPhone V4 — QR của nhóm
1. Nhóm tự cung cấp ảnh QR ngân hàng thực tế, lưu vào đường dẫn frontend/public/payment-qr.png
2. backend/config/application-local.properties: đặt cyberphone.bank-name, .bank-account, .bank-owner và cyberphone.payment-qr-url=/payment-qr.png
3. Ứng dụng KHÔNG tự xác nhận giao dịch từ ảnh QR. Nhân viên kiểm tra tiền thực nhận rồi xác nhận tại quản lý Thanh toán.
4. Không đặt mã QR không được kiểm chứng/QR giả làm dữ liệu mẫu.
