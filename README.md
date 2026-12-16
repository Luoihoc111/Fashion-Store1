# FashionStore Backend (`Fashion-Store1`)

![CI Status](https://github.com/Luoihoc111/Fashion-Store1/actions/workflows/ci.yml/badge.svg)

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

## Quy trình CI/CD (GitHub Actions + Docker)
- **CI (`.github/workflows/ci.yml`)**: tự động chạy Maven Test & Build JAR trên mọi `push` (`main`, `dat`, `hung`) và `pull_request` vào `main`.
- **CD (`.github/workflows/cd.yml`)**: chỉ chạy trên nhánh `main` sau khi job `test` PASS (`needs: test`), tự động build & push Docker image lên **Docker Hub**.
- **Cấu hình GitHub Secrets** (`Settings > Secrets and variables > Actions`):
  - `DOCKERHUB_USERNAME`: tên tài khoản Docker Hub
  - `DOCKERHUB_TOKEN`: Access Token của Docker Hub
- **Chạy bằng Docker Compose**:
  ```bash
  docker compose up -d --build
  ```

<!-- ci-test -->
