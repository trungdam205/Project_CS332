# TroSmart — Backend

> Spring Boot 3.x + Spring Security + JWT + MySQL + Google Gemini AI

---

## Yêu cầu

- **Java 21+** → tải tại [adoptium.net](https://adoptium.net)
- **Maven 3.8+** → tích hợp sẵn trong IntelliJ
- **MySQL 8.0** → qua XAMPP: [apachefriends.org](https://apachefriends.org)
- **IntelliJ IDEA** (Community hoặc Ultimate)

---

## Cài đặt sau khi clone

### Bước 1 — Chuẩn bị Database

1. Mở **XAMPP Control Panel** → bấm **Start** ở MySQL
2. Mở **MySQL Workbench** → kết nối `localhost:3306`
3. Chạy 2 file SQL theo thứ tự:

```sql
source ../database/schema.sql;
source ../database/seed.sql;
```

Hoặc trong Workbench: **File → Open SQL Script** → chọn file → bấm ⚡

✅ Verify: thấy database `trosmart` với 7 bảng là OK

---

### Bước 2 — Tạo file application.yml

Tạo file `src/main/resources/application.yml`:

```yaml
server:
  port: 8080

spring:
  datasource:
    url: jdbc:mysql://localhost:3306/trosmart?useSSL=false&serverTimezone=Asia/Ho_Chi_Minh
    username: ${DB_USERNAME:root}
    password: ${DB_PASSWORD:}
    driver-class-name: com.mysql.cj.jdbc.Driver
  jpa:
    hibernate:
      ddl-auto: validate
    show-sql: false
    properties:
      hibernate:
        dialect: org.hibernate.dialect.MySQL8Dialect
        format_sql: true

jwt:
  secret: ${JWT_SECRET:trosmart-super-secret-key-256-bits-long-enough}
  expiration: 86400000

gemini:
  api-key: ${GEMINI_API_KEY:your-gemini-api-key-here}
```

> ⚠️ File `application.yml` không được push lên Git!

---

### Bước 3 — Chạy project

Mở thư mục `backend/` trong **IntelliJ IDEA**:

1. Chờ IntelliJ tải dependencies (~2-3 phút lần đầu)
2. Mở file `src/main/java/com/trosmart/BackendApplication.java`
3. Bấm ▶️ **Run**

✅ Verify: console hiện `Started BackendApplication in X seconds` là OK

---

## Tài khoản demo

| Role | Email | Password |
|------|-------|----------|
| OWNER | owner@trosmart.vn | TroSmart@2026 |
| TENANT | khoa@gmail.com | TroSmart@2026 |

---

## Cấu trúc thư mục

```
src/main/java/com/trosmart/
│
├── BackendApplication.java       ← Entry point
│
├── config/                       ← M1 phụ trách
│   ├── SecurityConfig.java       ← Spring Security + CORS
│   ├── JwtAuthFilter.java        ← Filter xác thực JWT
│   └── JwtUtil.java              ← Tạo / validate JWT
│
├── controller/                   ← M2, M3 phụ trách
│   ├── AuthController.java       ← /api/auth/**
│   ├── RoomController.java       ← /api/rooms/**
│   ├── BillController.java       ← /api/bills/**
│   ├── PaymentController.java    ← /api/payments/**
│   ├── ContractController.java   ← /api/contracts/**
│   ├── RepairController.java     ← /api/repair-requests/**
│   ├── StatsController.java      ← /api/stats/**
│   └── ChatbotController.java    ← /api/chatbot/**
│
├── service/                      ← M2, M3 phụ trách
│   ├── AuthService.java
│   ├── RoomService.java
│   ├── BillService.java          ← Logic tính tiền điện/nước
│   ├── PaymentService.java
│   ├── StatsService.java
│   └── ChatbotService.java       ← Gọi Gemini API
│
├── repository/                   ← M1 phụ trách
│   ├── UserRepository.java
│   ├── RoomRepository.java
│   ├── BillRepository.java
│   └── PaymentRepository.java
│
├── model/                        ← M1 phụ trách
│   ├── User.java
│   ├── Room.java
│   ├── Bill.java
│   ├── Payment.java
│   ├── Contract.java
│   ├── RepairRequest.java
│   └── enums/
│       ├── Role.java             ← OWNER, TENANT
│       ├── RoomStatus.java
│       └── BillStatus.java
│
└── dto/                          ← M2, M3 phụ trách
    ├── request/
    │   ├── LoginRequest.java
    │   ├── RegisterRequest.java
    │   └── CreateBillRequest.java
    └── response/
        ├── LoginResponse.java    ← { token, role, fullName }
        └── ApiResponse.java      ← Wrapper chung
```

---

## API Endpoints

### Authentication
```
POST  /api/auth/login       ← Đăng nhập, nhận JWT
POST  /api/auth/register    ← Tạo tài khoản (OWNER only)
GET   /api/auth/me          ← Xem profile
PUT   /api/auth/password    ← Đổi mật khẩu
```

### Rooms
```
GET   /api/rooms            ← Danh sách phòng (OWNER)
POST  /api/rooms            ← Tạo phòng (OWNER)
PUT   /api/rooms/{id}       ← Cập nhật phòng (OWNER)
GET   /api/rooms/my-room    ← Phòng của mình (TENANT)
```

### Bills
```
GET   /api/bills            ← Tất cả hóa đơn (OWNER)
POST  /api/bills            ← Tạo hóa đơn + tính tiền (OWNER)
GET   /api/bills/my-bills   ← Hóa đơn cá nhân (TENANT)
```

### Payments
```
POST  /api/payments         ← Ghi nhận thanh toán
GET   /api/payments/history ← Lịch sử thanh toán
```

### Stats (OWNER only)
```
GET   /api/stats/overview   ← Dashboard KPI
GET   /api/stats/revenue    ← Doanh thu theo tháng
```

### Chatbot
```
POST  /api/chatbot/message  ← Gửi tin nhắn AI
```

---

## Test API bằng Postman

1. Tải Postman tại [postman.com](https://postman.com)
2. Đăng nhập lấy token:

```
POST http://localhost:8080/api/auth/login
Body (JSON):
{
  "email": "owner@trosmart.vn",
  "password": "TroSmart@2026"
}
```

3. Copy `token` từ response
4. Các request tiếp theo thêm Header:
```
Authorization: Bearer <token>
```

---

## Lỗi hay gặp

| Lỗi | Nguyên nhân | Fix |
|-----|-------------|-----|
| `Communications link failure` | XAMPP MySQL chưa Start | Mở XAMPP → Start MySQL |
| `Unknown database 'trosmart'` | Chưa chạy schema.sql | Chạy schema.sql trong Workbench |
| `Access denied for user 'root'` | Sai password | Kiểm tra lại password trong application.yml |
| `Port 8080 already in use` | Có app khác dùng cổng 8080 | Đổi `server.port: 8081` |
| `CORS error` từ Frontend | Chưa config CORS | Kiểm tra SecurityConfig.java |

---

## Chạy Tests

```bash
mvn test
```

---

## Deploy lên Railway

1. Tạo tài khoản tại [railway.app](https://railway.app)
2. New Project → Deploy from GitHub
3. Set biến môi trường trên Railway dashboard:

```
DB_USERNAME     = root
DB_PASSWORD     = [Railway tự tạo]
JWT_SECRET      = [tự đặt key bí mật]
GEMINI_API_KEY  = [lấy tại aistudio.google.com]
```

---

## Phân công

| Member | Phụ trách |
|--------|-----------|
| M1 | config/, model/, repository/ |
| M2 | AuthController, RoomController, AuthService, RoomService |
| M3 | BillController, PaymentController, BillService, PaymentService |
