# CyberPhone Sprint 2 — Hướng dẫn cài đặt và demo

## 1. Công nghệ và điều kiện

- Java Development Kit 17 **có javac**, Maven 3.9+, SQL Server 2019+, Node.js phù hợp Vite 7 (khuyến nghị 20.19+ hoặc 22.12+), npm.
- Spring Boot 3.5.16, Spring Data JPA, Spring Security, SQL Server JDBC, JJWT 0.12.6; Vue 3, Vite 7, Axios, Vue Router. Version Spring.
- Port backend 8080; frontend dev 5173.

## 2. Khởi tạo SQL Server trên database DEV/TEST

1. Tạo backup nếu đã có database và kiểm tra quyền của người chạy script.
2. Chạy **database/CyberPhone_SQLServer_Baseline.sql** bằng SSMS/sqlcmd.
3. Chạy **database/S2_01_add_category_visibility.sql**. Script chỉ thêm cột `Category.is_active` nếu chưa có.
4. Trên database DEV/TEST riêng, chạy **database/S2_01_seed_dev.sql**: các vai trò, một danh mục và một iPhone Demo với tồn kho ban đầu 0.
5. Kiểm tra `SELECT TOP 5 * FROM dbo.[ProductVariant]`, `SELECT * FROM dbo.[Role]`, `SELECT COL_LENGTH('dbo.Category','is_active')`. Không chạy hai stored procedure xác nhận nhập/xuất như một phần seed.

Nếu source SQL chính đã chạy trên database có schema khác, script gốc **không phải migration đồng bộ schema**. Phải so sánh DDL trước khi dùng `ddl-auto=validate`.

## 3. Backend

```bash
export DB_URL='jdbc:sqlserver://localhost:1433;databaseName=CyberPhoneDB;encrypt=true;trustServerCertificate=true'
export DB_USER='cyberphone_app'
export DB_PASSWORD='YOUR_DEV_DB_PASSWORD'
export JWT_SECRET_BASE64="$(openssl rand -base64 32)"
export CORS_ORIGIN='http://localhost:5173'
cd backend
mvn clean test
mvn spring-boot:run
```

```bash
cd backend
Set-ExecutionPolicy -Scope Process -ExecutionPolicy Bypass
.\run-backend.ps1
```

Lưu JWT secret cố định trong secret manager khi restart cần giữ token còn hiệu lực; `openssl` ở trên chỉ là ví dụ tạo key DEV. `trustServerCertificate=true` chỉ phù hợp máy dev đã kiểm soát; production phải xác minh TLS chứng chỉ thật.

**Tạo tài khoản admin DEV an toàn:** Chỉ trong database phát triển, sau khi seed role ADMIN, cấu hình thêm:

```bash
export SPRING_PROFILES_ACTIVE=dev
export DEV_ADMIN_ENABLED=true
export DEV_ADMIN_EMAIL='dev-admin@example.invalid'
export DEV_ADMIN_PASSWORD='CHANGE_TO_LONG_RANDOM_PASSWORD'
mvn spring-boot:run
```

Module `DevAdminBootstrap` chỉ tạo username `cyberadmin` khi chưa có; không cấp quyền cho account tồn tại. Sau lần bootstrap, tắt `DEV_ADMIN_ENABLED`. Đăng nhập demo bằng `cyberadmin` và mật khẩu do **bạn** chọn. Không dùng password ví dụ nguyên văn.

## 4. Frontend

```bash
cd frontend
npm install
npm run dev
```

Vào `http://localhost:5173/products`. Với proxy Vite mặc định, URL `/api` được chuyển đến Spring Boot port 8080. Deploy khác host: cấu hình `VITE_API_ORIGIN` trong môi trường build, không thêm đuôi `/api` vào biến. Test build: `npm run build`.