# AutoTestFlow

**Web & API Automated Test Runner** — tạo kịch bản kiểm thử cho một URL bất kỳ, chạy bất đồng bộ bằng
Selenium WebDriver (headless Chrome), xem log từng bước và screenshot tại bước lỗi.

## Tech stack

- **Backend:** Java 21, Spring Boot 3.5, Spring Data JPA, Bean Validation, Lombok, Maven
- **Automation:** Selenium WebDriver 4 (Selenium Manager tự tải driver — không cần WebDriverManager)
- **Database:** H2 (dev, mặc định) / MySQL (profile `mysql`)
- **Async:** `@Async` + `ThreadPoolTaskExecutor`
- **Frontend:** React + Vite + Tailwind CSS

## Tính năng (Phase 1 – MVP)

- CRUD Project → Test Suite → Test Case → Test Steps
- Step actions: `NAVIGATE`, `CLICK`, `TYPE`, `CLEAR`, `ASSERT_TEXT`, `ASSERT_TITLE`, `ASSERT_VISIBLE`, `ASSERT_URL`, `WAIT`, `SCREENSHOT`
- Chạy test async (API trả `202` ngay), trạng thái `PENDING → RUNNING → PASSED/FAILED/ERROR`
- Log từng bước + screenshot tự động tại bước lỗi
- Dashboard thống kê Pass/Fail

## Chạy local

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

## Tài liệu

- [Thiết kế hệ thống, schema, API, lộ trình](docs/DESIGN.md)
- [Schema MySQL](docs/schema-mysql.sql)

## Lộ trình

- [x] Phase 1 — MVP: CRUD + Selenium async runner + log/screenshot
- [ ] Phase 2 — Report HTML/PDF, dashboard nâng cao
- [ ] Phase 3 — Docker Compose (backend + MySQL + selenium/standalone-chrome)
- [ ] Phase 4 — AI (Gemini) sinh test steps từ mô tả tiếng Việt/Anh
