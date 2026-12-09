# FashionStore Backend (`Fashion-Store1`)

Backend API cho hệ thống thương mại điện tử thời trang **FashionStore**, xây dựng bằng **Spring Boot 3 (Java 17)**, **Spring Security + JWT + RBAC**, **MySQL**, và tích hợp thanh toán **VNPay v2.1.0** (hỗ trợ cả VNPay Sandbox thật và Sandbox QR nội bộ).

## Yêu cầu môi trường
- **Java 17+** & Maven Wrapper (`./mvnw` / `mvnw.cmd`)
- **MySQL 8+** (database `web`, cấu hình trong `src/main/resources/application.yml`)

## Chạy ứng dụng (`http://localhost:8090`)
```bash
./mvnw spring-boot:run
```
Kiểm tra trạng thái: `GET http://localhost:8090/actuator/health`

## Chạy Unit Tests
```bash
./mvnw test
```

## Tài khoản mẫu
- **Admin**: `0900000002` / `123456`
- **Khách hàng**: `0900000001` / `123456`
