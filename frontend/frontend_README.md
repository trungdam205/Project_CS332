# TroSmart — Frontend

> React.js + Vite + Tailwind CSS + Axios + Chart.js

---

## Yêu cầu

- **Node.js** 18+ → tải tại [nodejs.org](https://nodejs.org)
- **npm** 9+ (đi kèm Node.js)
- Backend Spring Boot đang chạy tại `localhost:8080`

---

## Cài đặt sau khi clone

```bash
# 1. Di chuyển vào thư mục frontend
cd frontend

# 2. Cài tất cả dependencies
npm install

# 3. Tạo file .env (copy từ .env.example)
cp .env.example .env
```

> ⚠️ File `.env` không được push lên Git — phải tạo thủ công!

---

## File .env

Tạo file `.env` trong thư mục `frontend/` với nội dung:

```
VITE_API_URL=http://localhost:8080
```

---

## Chạy development

```bash
npm run dev
```

Mở trình duyệt: **http://localhost:5173**

---

## Danh sách packages đã cài

| Package | Version | Dùng để |
|---------|---------|---------|
| `react` | 18.x | UI framework |
| `react-dom` | 18.x | Render React |
| `react-router-dom` | 6.x | Điều hướng giữa các trang |
| `axios` | 1.x | Gọi REST API |
| `chart.js` | 4.x | Vẽ biểu đồ |
| `react-chartjs-2` | 5.x | Wrapper Chart.js cho React |
| `tailwindcss` | 4.x | Styling CSS |
| `postcss` | 8.x | Xử lý CSS |
| `autoprefixer` | 10.x | Tự thêm vendor prefix CSS |

---

## Cấu trúc thư mục

```
src/
├── api/                  ← Axios API calls
│   ├── axiosInstance.js  ← Base config + JWT interceptor
│   ├── authApi.js
│   ├── roomApi.js
│   ├── billApi.js
│   └── paymentApi.js
│
├── context/
│   └── AuthContext.jsx   ← Lưu token + user info toàn app
│
├── pages/
│   ├── LoginPage.jsx
│   ├── owner/            ← Trang dành cho OWNER
│   └── tenant/           ← Trang dành cho TENANT
│
├── components/
│   ├── layout/
│   │   ├── Sidebar.jsx
│   │   └── ProtectedRoute.jsx
│   ├── ui/
│   └── charts/
│
└── utils/
    ├── formatCurrency.js
    └── formatDate.js
```

---

## Tài khoản demo

| Role | Email | Password |
|------|-------|----------|
| OWNER | owner@trosmart.vn | TroSmart@2026 |
| TENANT | khoa@gmail.com | TroSmart@2026 |

---

## Lệnh build production

```bash
npm run build
```

File output nằm trong thư mục `dist/` — upload lên Vercel để deploy.

---

## Phân công

| Member | Phụ trách |
|--------|-----------|
| M4 | AuthContext, LoginPage, Owner pages |
| M5 | API layer, Tenant pages, Charts |
