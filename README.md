# Fashion-Store1

Hệ thống thương mại điện tử thời trang **FashionStore** gồm 2 phần:
- `BE/`: Backend Spring Boot 3 (Java 17, Spring Security + JWT + RBAC, MySQL, VNPay v2.1.0, quản lý sản phẩm Áo/Quần/Giày, đơn hàng, phiếu giảm giá).
- `FE/`: Frontend React + TypeScript + Vite + Tailwind CSS (trang mua sắm khách hàng & cổng quản trị Admin `/admin`).

## Yêu cầu môi trường
- **Java 17+** & Maven Wrapper (`BE/mvnw` / `BE/mvnw.cmd`)
- **MySQL 8+** (database `web`, cấu hình trong `BE/src/main/resources/application.yml`)
- **Node.js LTS** (`npm install`)

## Cách chạy nhanh

### 1. Backend (`http://localhost:8090`)
```bash
cd BE
./mvnw spring-boot:run
```
Kiểm tra: `GET http://localhost:8090/actuator/health`

### 2. Frontend (`http://localhost:3000`)
```bash
cd FE
npm install
npm run dev
```

## Tài khoản mẫu
- **Admin**: `0900000002` / `123456` (`/admin`)
- **Khách hàng**: `0900000001` / `123456`
