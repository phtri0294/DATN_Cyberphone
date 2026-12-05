## Cấu trúc thư mục

```
CyberPhone_DATN_CODE0083/
├── backend/                 # Spring Boot (Java 21), pom.xml, setup-local.ps1, run-backend.ps1
│   └── src/main/java/cyberphone/com/
│       ├── account/         đăng nhập, JWT, phân quyền, hồ sơ, quản lý người dùng
│       ├── cart/            giỏ hàng theo tài khoản
│       ├── catalog/         sản phẩm/phiên bản/ảnh/danh mục (public + quản trị)
│       ├── discount/        mã giảm giá
│       ├── order/           giỏ → checkout → vòng đời đơn → fulfillment → POS
│       ├── payment/         đọc giao dịch, hoàn tiền (đọc)
│       ├── returns/         trả hàng + kiểm định
│       ├── review/          yêu thích + đánh giá + kiểm duyệt
│       ├── warehouse/       kho, phiếu nhập, IMEI, tồn kho
│       ├── security/        JWT RS256, phiên, quyết định truy cập
│       ├── config/          cấu hình Security boundary, wiring
│       ├── common/          Envelope (khung phản hồi), xử lý lỗi toàn cục
│       └── ops/             preflight kiểm tra cấu hình
├── frontend/                # Vue 3 + Vite
│   └── src/
│       ├── services/api.js  # adapter /api/v1 (trọng tâm tích hợp FE↔BE)
│       ├── stores/cart.js   # giỏ xem trước (localStorage)
│       ├── router.js        # định tuyến + guard phân quyền
│       ├── layouts/ components/ views/  # giao diện (management/* = khu quản trị)
├── database/sqlserver/      # script SQL Server (schema, seed, phân quyền)
├── docs/                    # tài liệu trạng thái sprint/audit
├── tests/                   # kiểm tra tĩnh (audit API contract, verify script)
├── scripts/                 # run-tests.ps1, start-backend.ps1, start-frontend.ps1
└── README.md, START_CODE0083.md, TOM_TAT_*.md
```

## Yêu cầu môi trường

- JDK 21 và Maven (kiểm tra `java -version`, `mvn -version` đều là 21).
- Node.js + npm.
- SQL Server Database Engine (SSMS chỉ là công cụ kết nối).

## Cài database (một lần, trên SQL Server DEV)

Mở SSMS, kết nối đúng SQL Server DEV, chạy theo đúng thứ tự:

1. `database/sqlserver/00_SETUP_ALL_DEV.sql` — tạo database `Cyberphone_DATN_CODE0083` + schema (28 bảng nền). Cờ reset mặc định `0` (không xóa dữ liệu).
2. `database/sqlserver/01_SETUP_ALL_DEV.sql` — nạp dữ liệu mẫu (tài khoản demo, danh mục, sản phẩm, tồn kho, mã giảm giá `DEMO50K`, nhà cung cấp). Chạy lại an toàn.
3. `database/sqlserver/08_SETUP_ROLE_PERMISSIONS_DEV.sql` — tạo bảng `RolePermission` và grant quyền mặc định. Chạy lại an toàn.


## Cấu hình và chạy backend

```powershell
cd backend
.\setup-local.ps1      # nhập host/cổng/tài khoản SQL Server; tạo config/backend.local.env + khóa JWT DEV
.\run-backend.ps1      # chạy backend, mặc định cổng 8080
```

## Chạy frontend

```powershell
cd frontend
npm.cmd ci
npm.cmd run dev        # http://localhost:5173 ; Vite proxy /api -> localhost:8080
```
