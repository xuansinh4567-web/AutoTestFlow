# AutoTestFlow

[![CI](https://github.com/xuansinh4567-web/AutoTestFlow/actions/workflows/ci.yml/badge.svg)](https://github.com/xuansinh4567-web/AutoTestFlow/actions/workflows/ci.yml)

**Web & API Automated Test Runner** — tạo kịch bản kiểm thử cho một URL bất kỳ, chạy bất đồng bộ bằng
Selenium WebDriver (headless Chrome), xem log từng bước và screenshot tại bước lỗi.

## Tech stack

- **Backend:** Java 21, Spring Boot 3.5, Spring Data JPA, Bean Validation, Lombok, Maven
- **Automation:** Selenium WebDriver 4 (Selenium Manager tự tải driver — không cần WebDriverManager)
- **Database:** H2 (dev, mặc định) / MySQL (profile `mysql`)
- **Report:** Thymeleaf (HTML) + openhtmltopdf (PDF, font DejaVu hỗ trợ tiếng Việt)
- **Async:** `@Async` + `ThreadPoolTaskExecutor`
- **Frontend:** React + Vite + Tailwind CSS
- **DevOps:** Docker (multi-stage), Docker Compose, Selenium Grid (`selenium/standalone-chrome`), nginx, GitHub Actions
- **AI:** Gemini API (structured JSON output) + jsoup đọc trang đích để lấy locator thật

## Tính năng (Phase 1 – MVP)

- CRUD Project → Test Suite → Test Case → Test Steps
- Step actions: `NAVIGATE`, `CLICK`, `TYPE`, `CLEAR`, `ASSERT_TEXT`, `ASSERT_TITLE`, `ASSERT_VISIBLE`, `ASSERT_URL`, `WAIT`, `SCREENSHOT`
- `NAVIGATE` nhận URL đầy đủ hoặc đường dẫn tương đối như `/login`, được nối sau **Base URL** của project lúc chạy
  (đổi Base URL staging → production là mọi step tương đối đi theo)
- Chạy test async (API trả `202` ngay), trạng thái `PENDING → RUNNING → PASSED/FAILED/ERROR`
- Log từng bước + screenshot tự động tại bước lỗi; nút **Chạy lại** / **Sửa test** ngay trên trang kết quả
- Cảnh báo khi rời trang test case còn thay đổi chưa lưu
- Dashboard thống kê Pass/Fail

## Tính năng (Phase 2 – Report & Dashboard)

- Báo cáo mỗi run dạng **HTML tự chứa** (ảnh nhúng base64) và **PDF** A4
- Chạy **cả test suite** bằng một request (các run chia nhau thread pool)
- Dashboard: biểu đồ Pass/Fail/Error theo ngày (7/14/30 ngày), test case hay fail, thời gian chạy trung bình

## Tính năng (Phase 4 – AI sinh test steps)

Mô tả luồng test bằng tiếng Việt/Anh, ví dụ *"Mở trang đăng nhập, nhập username tomsmith, bấm Login, kiểm tra
có thông báo You logged into a secure area!"* → AI trả về **bản nháp** steps để xem và sửa trước khi lưu.

- Backend đọc HTML của Start URL (jsoup), rút ra input/button/link kèm locator gợi ý (ID > NAME > LINK_TEXT > CSS)
  và đưa vào prompt → AI dùng **locator có thật** thay vì đoán
- Gemini trả JSON theo **JSON Schema** (structured output), không phải cắt chuỗi từ văn bản tự do
- Không tin output AI: mọi step qua `StepValidator`, step sai bị loại kèm cảnh báo; prompt coi nội dung trang là dữ liệu (chống prompt injection)
- Bật bằng biến môi trường `GEMINI_API_KEY` (lấy miễn phí tại https://aistudio.google.com/apikey); không có key thì tính năng tự ẩn

```powershell
# Chạy local với AI
$env:GEMINI_API_KEY="<key của bạn>"; cd backend; mvn spring-boot:run
```
Với Docker: đặt `GEMINI_API_KEY=...` trong file `.env` rồi `docker compose up -d`.

## Chạy bằng Docker (khuyên dùng)

Chỉ cần Docker Desktop — không cần cài Java, Node, MySQL hay Chrome.

```bash
docker compose up -d --build
```

| Service | URL | Ghi chú |
|---|---|---|
| Ứng dụng | http://localhost:3000 | nginx phục vụ React, proxy `/api` sang backend |
| Backend API | http://localhost:8081/api | 8081 để không trùng backend chạy local |
| Selenium Grid | http://localhost:4444 | trạng thái session Chrome |
| Xem Chrome chạy trực tiếp | http://localhost:7900 | noVNC, mật khẩu `secret` |
| MySQL | `localhost:3307` | user/password `autotestflow` |

Đổi cổng, mật khẩu, số run chạy song song: copy `.env.example` thành `.env` rồi sửa.
Dừng: `docker compose down` (thêm `-v` để xóa luôn dữ liệu MySQL và screenshot).

```
frontend (nginx :3000) ──/api──▶ backend (Spring Boot) ──JDBC──▶ mysql
                                        │
                                        └──WebDriver──▶ selenium/standalone-chrome
```

## Chạy local (không Docker)

Yêu cầu: JDK 21+, Maven 3.9+, Node 20+, Google Chrome.

```bash
# Backend  (http://localhost:8080)
cd backend
mvn spring-boot:run

# Frontend (http://localhost:5173)
cd frontend
npm install
npm run dev
```

Dùng MySQL thay H2: tạo DB `autotestflow` rồi chạy
`mvn spring-boot:run -Dspring-boot.run.profiles=mysql` (sửa user/password trong `application-mysql.yml`).

H2 console: http://localhost:8080/h2-console (JDBC URL `jdbc:h2:file:./data/autotestflow`, user `sa`).

## Test

```bash
cd backend
mvn test   # gồm test end-to-end chạy Chrome headless thật
```

## Lưu ý bảo mật

AutoTestFlow **không có đăng nhập** và được thiết kế để chạy trên máy cá nhân hoặc trong mạng nội bộ tin cậy.
Ai truy cập được UI/API đều có thể bắt trình duyệt mở một URL bất kỳ, kể cả URL nội bộ (đây là bản chất
của một test runner). Tính năng AI đọc trang Start URL rồi gửi danh sách phần tử lên Gemini. Đừng mở cổng ra
Internet.

Những gì đã chặn sẵn:
- Step `NAVIGATE` chỉ nhận `http://`, `https://`, `data:` hoặc `/đường-dẫn` (nối sau Base URL, vốn bắt buộc là
  http/https): không mở được `file://` để đọc file trên máy chạy Chrome
- Tên project/suite/case được escape ở UI, báo cáo HTML và PDF (chống XSS); đường dẫn screenshot không thoát ra
  ngoài thư mục ảnh
- API key chỉ đọc từ biến môi trường, không lưu trong repo hay database

## Tài liệu

- [Thiết kế hệ thống, schema, API, lộ trình](docs/DESIGN.md)
- [Schema MySQL](docs/schema-mysql.sql)

## Lộ trình

- [x] Phase 1 — MVP: CRUD + Selenium async runner + log/screenshot
- [x] Phase 2 — Report HTML/PDF, chạy cả suite, dashboard nâng cao
- [x] Phase 3 — Docker Compose (backend + MySQL + selenium/standalone-chrome + nginx), CI GitHub Actions
- [x] Phase 4 — AI (Gemini) sinh test steps từ mô tả tiếng Việt/Anh, đọc trang để lấy locator thật
