# 🏠 TroSmart — Hệ thống Quản lý Phòng trọ Thông minh

> Smart Room Rental Management System — Spring Boot + React.js + MySQL

![Spring Boot](https://img.shields.io/badge/Spring_Boot-3.x-6DB33F?logo=springboot&logoColor=white)
![React](https://img.shields.io/badge/React-18.x-61DAFB?logo=react&logoColor=black)
![MySQL](https://img.shields.io/badge/MySQL-8.0-4479A1?logo=mysql&logoColor=white)
![Java](https://img.shields.io/badge/Java-17+-ED8B00?logo=openjdk&logoColor=white)

---

## 📋 Giới thiệu

TroSmart là ứng dụng web quản lý nhà trọ phục vụ 2 nhóm người dùng:

| Role | Mô tả | Tính năng chính |
|------|-------|-----------------|
| **OWNER** | Chủ nhà | Quản lý phòng, tính tiền điện/nước, thu tiền, dashboard |
| **TENANT** | Người thuê | Xem hóa đơn, thanh toán online, báo sự cố |

---

## 🛠️ Công nghệ sử dụng

### Backend
- **Java 17+** + **Spring Boot 3.x**
- **Spring Security** + **JWT** (JSON Web Token) — xác thực & phân quyền
- **Spring Data JPA** + **Hibernate** — kết nối database
- **MySQL 8.0** — database chính
- **Google Gemini API** — AI Chatbot

### Frontend
- **React.js 18** + **Vite** — SPA framework
- **React Router DOM** — điều hướng
- **Axios** — gọi REST API
- **Tailwind CSS** — styling
- **Chart.js** + **react-chartjs-2** — biểu đồ

### Deploy
- Backend: [Railway.app](https://railway.app) (free tier)
- Frontend: [Vercel](https://vercel.com) (free tier)

---

## 🚀 Cài đặt và chạy local

### Yêu cầu môi trường

Đảm bảo đã cài đặt:

| Tool | Version | Link tải |
|------|---------|---------|
| Java JDK | 17+ | [adoptium.net](https://adoptium.net) |
| Maven | 3.8+ | Tích hợp trong IntelliJ |
| Node.js | 18+ | [nodejs.org](https://nodejs.org) |
| MySQL | 8.0 | Qua XAMPP: [apachefriends.org](https://apachefriends.org) |
| IntelliJ IDEA | Community | [jetbrains.com](https://jetbrains.com/idea) |
| VS Code | Latest | [code.visualstudio.com](https://code.visualstudio.com) |

---

### Bước 1 — Chuẩn bị Database

1. Mở **XAMPP Control Panel** → Start **MySQL**
2. Mở **MySQL Workbench** → kết nối với `localhost:3306`
3. Chạy file SQL:

```sql
-- Chạy theo thứ tự:
source database/schema.sql;
source database/seed.sql;
```

Hoặc trong MySQL Workbench: **File → Open SQL Script** → chọn từng file → bấm ⚡

**Verify:** Database `trosmart` xuất hiện với 7 bảng là OK ✅

---

### Bước 2 — Chạy Backend (Spring Boot)

1. Mở thư mục `backend/` trong **IntelliJ IDEA**

2. Tạo file `backend/src/main/resources/application.yml`:

```yaml
server:
  port: 8080

spring:
  datasource:
    url: jdbc:mysql://localhost:3306/trosmart?useSSL=false&serverTimezone=Asia/Ho_Chi_Minh
    username: root
    password:         # để trống nếu XAMPP không đặt password
    driver-class-name: com.mysql.cj.jdbc.Driver
  jpa:
    hibernate:
      ddl-auto: validate   # validate khi schema đã có, update khi dev
    show-sql: false
    properties:
      hibernate:
        dialect: org.hibernate.dialect.MySQL8Dialect
        format_sql: true

jwt:
  secret: trosmart-secret-key-256-bit-minimum-length-here  # đổi key này
  expiration: 86400000   # 24 giờ tính bằng millisecond

gemini:
  api-key: YOUR_GEMINI_API_KEY   # lấy tại aistudio.google.com
```

3. Chạy `TroSmartApplication.java` (click ▶️ trong IntelliJ)

4. **Verify:** Mở Postman → `GET http://localhost:8080/api/health` → trả `200 OK` ✅

---

### Bước 3 — Chạy Frontend (React)

```bash
# Di chuyển vào thư mục frontend
cd frontend

# Cài dependencies lần đầu
npm install

# Tạo file .env
echo "VITE_API_URL=http://localhost:8080" > .env

# Chạy development server
npm run dev
```

Mở trình duyệt: **http://localhost:5173** ✅

---

### Tài khoản demo (từ seed.sql)

| Role | Email | Password |
|------|-------|----------|
| OWNER | owner@trosmart.vn | TroSmart@2026 |
| TENANT | khoa@gmail.com | TroSmart@2026 |
| TENANT | binh@gmail.com | TroSmart@2026 |

---

## 📁 Cấu trúc dự án

```
trosmart/
├── backend/                    ← Spring Boot
│   └── src/main/java/com/trosmart/
│       ├── config/             ← Security, JWT
│       ├── controller/         ← REST API endpoints
│       ├── service/            ← Business logic
│       ├── repository/         ← Database queries (JPA)
│       ├── model/              ← Entity classes
│       └── dto/                ← Request/Response DTOs
│
├── frontend/                   ← React.js
│   └── src/
│       ├── api/                ← Axios API calls
│       ├── context/            ← AuthContext (JWT state)
│       ├── pages/owner/        ← OWNER screens
│       ├── pages/tenant/       ← TENANT screens
│       └── components/         ← Reusable components
│
└── database/
    ├── schema.sql              ← Tạo 7 bảng
    └── seed.sql                ← Dữ liệu mẫu
```

---

## 🔌 API Endpoints tổng quan

### Authentication
```
POST   /api/auth/login          ← Đăng nhập, nhận JWT token
POST   /api/auth/register       ← Tạo tài khoản mới (OWNER only)
GET    /api/auth/me             ← Xem profile của mình
PUT    /api/auth/password       ← Đổi mật khẩu
```

### Rooms
```
GET    /api/rooms               ← Danh sách phòng (OWNER)
POST   /api/rooms               ← Tạo phòng mới (OWNER)
PUT    /api/rooms/{id}          ← Cập nhật phòng (OWNER)
GET    /api/rooms/my-room       ← Xem phòng của mình (TENANT)
```

### Bills
```
GET    /api/bills               ← Tất cả hóa đơn (OWNER)
POST   /api/bills               ← Tạo hóa đơn + tính tiền (OWNER)
GET    /api/bills/my-bills      ← Hóa đơn cá nhân (TENANT)
```

### Payments
```
POST   /api/payments            ← Ghi nhận thanh toán
GET    /api/payments/history    ← Lịch sử thanh toán
```

### Stats (OWNER only)
```
GET    /api/stats/overview      ← Dashboard KPI
GET    /api/stats/revenue       ← Doanh thu theo tháng
```

### Chatbot
```
POST   /api/chatbot/message     ← Gửi tin nhắn, nhận AI reply
```

---

## 👥 Phân công thành viên

| Member | Phụ trách | Files chính |
|--------|-----------|-------------|
| M1 | Backend Lead | config/, model/, repository/ |
| M2 | Backend Dev | controller/Auth+Room, service/Auth+Room |
| M3 | Backend Dev | controller/Bill+Payment, service/Bill+Payment |
| M4 | Frontend Dev | context/, pages/LoginPage, pages/owner/ |
| M5 | Frontend Lead | api/, pages/tenant/, components/charts/, README |

---

## 🌿 Git Workflow

```bash
# Clone project
git clone https://github.com/[your-team]/trosmart.git

# Tạo branch mới khi làm feature
git checkout -b feature/auth

# Commit theo format
git commit -m "feat: add JWT login API"
git commit -m "fix: correct bill calculation"
git commit -m "docs: update README"

# Push và tạo Pull Request lên develop
git push origin feature/auth
```

**Branch structure:**
```
main          ← Production (chỉ merge khi demo)
develop       ← Tích hợp chính
feature/auth  ← M2
feature/rooms ← M3
feature/bills ← M3
feature/fe-*  ← M4, M5
```

---

## 🧪 Chạy Tests

```bash
# Backend unit tests
cd backend
mvn test

# Xem test report
open target/surefire-reports/index.html
```

---

## 🌐 Deploy

### Backend lên Railway
```bash
# Cài Railway CLI
npm install -g @railway/cli

# Login và deploy
railway login
railway up
```

### Frontend lên Vercel
```bash
# Cài Vercel CLI
npm install -g vercel

# Build và deploy
cd frontend
vercel --prod
```

---

## 📞 Liên hệ nhóm

| Thành viên | Vai trò | GitHub |
|------------|---------|--------|
| [Member 1] | Backend Lead | @... |
| [Member 2] | Backend Dev | @... |
| [Member 3] | Backend Dev | @... |
| [Member 4] | Frontend Dev | @... |
| [Member 5] | Frontend Lead | @... |

---

*TroSmart — Software Engineering Project — [Điền tên trường/lớp]*
#   P r o j e c t _ C S 3 3 2 
 
 
