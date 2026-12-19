# AutoTestFlow — Thiết kế hệ thống (Phase 1)

## 1. Kiến trúc & Execution Flow

```
┌──────────────┐  REST/JSON   ┌───────────────────────── Spring Boot ─────────────────────────┐
│ React (Vite) │ ───────────▶ │ Controller ─▶ Service ─▶ Repository (JPA) ─▶ H2 / MySQL         │
│  Dashboard   │ ◀─ polling ─ │                  │                                             │
└──────────────┘  2s/lần      │                  └─▶ TestRunExecutor (@Async, thread pool)    │
                              │                         └─▶ SeleniumStepRunner ─▶ Headless Chrome│
                              │                         └─▶ lưu log + screenshot (./data/screens)│
                              └────────────────────────────────────────────────────────────────┘
```

1. **FE** gọi `POST /api/test-cases/{id}/runs`.
2. **TestRunService** tạo bản ghi `test_runs` với status `PENDING`, commit transaction, rồi gọi
   `TestRunExecutor.execute(runId)` (phương thức `@Async`) → trả ngay **202 Accepted** + `runId`.
   HTTP request không bị chặn bởi Selenium.
3. **Executor** (chạy trên thread pool `testRunExecutor`, core=2) đổi status → `RUNNING`, mở
   `ChromeDriver` headless, chạy tuần tự từng `test_steps` theo `step_order`.
4. Mỗi step ghi 1 dòng `test_run_logs` (PASSED/FAILED, message, duration). Step lỗi → chụp
   screenshot (`data/screenshots/{runId}/step-{n}.png`), lưu đường dẫn vào log, dừng run.
5. Kết thúc: status `PASSED`/`FAILED`/`ERROR`, `finished_at`, `driver.quit()` trong `finally`.
6. **FE** poll `GET /api/runs/{id}` mỗi 2 giây cho tới khi status không còn PENDING/RUNNING, rồi hiển
   thị log + ảnh (`GET /api/runs/{id}/logs/{logId}/screenshot`).

> Vì sao polling thay vì WebSocket? Đơn giản, dễ debug bằng DevTools/Postman. Có thể nâng lên SSE ở phase sau.

**Lưu ý quan trọng:** gọi method `@Async` phải đi qua Spring proxy (bean khác), không gọi
`this.execute()` trong cùng class — nếu không sẽ chạy đồng bộ.

## 2. Database Schema

```
projects 1───* test_suites 1───* test_cases 1───* test_steps
                                     │
                                     └──* test_runs 1───* test_run_logs
```

| Bảng | Cột chính |
|---|---|
| `projects` | id, name (unique), description, base_url, created_at |
| `test_suites` | id, project_id FK, name, description, created_at |
| `test_cases` | id, suite_id FK, name, description, start_url, created_at |
| `test_steps` | id, case_id FK, step_order, action (enum), locator_type, locator_value, input_value, expected_value, timeout_ms |
| `test_runs` | id, case_id FK, status (PENDING/RUNNING/PASSED/FAILED/ERROR), started_at, finished_at, duration_ms, total_steps, passed_steps, error_message, created_at |
| `test_run_logs` | id, run_id FK, step_order, action, status, message, screenshot_path, duration_ms, created_at |

**Step actions:** `NAVIGATE`, `CLICK`, `TYPE`, `CLEAR`, `ASSERT_TEXT`, `ASSERT_TITLE`,
`ASSERT_VISIBLE`, `ASSERT_URL`, `WAIT`, `SCREENSHOT`.
**Locator types:** `CSS`, `XPATH`, `ID`, `NAME`, `LINK_TEXT`.

DDL tham khảo cho MySQL ở [`schema-mysql.sql`](schema-mysql.sql). Dev mặc định dùng H2 file
(`ddl-auto=update`) để chạy được ngay, không cần cài DB.

## 3. Cấu trúc thư mục

```
AutoTestFlow/
├── backend/
│   ├── pom.xml
│   └── src/main/java/com/autotestflow/
│       ├── AutoTestFlowApplication.java
│       ├── config/        AsyncConfig, WebConfig (CORS), SeleniumProperties
│       ├── controller/    ProjectController, TestSuiteController, TestCaseController, TestRunController
│       ├── dto/           request/*, response/* (record)
│       ├── entity/        Project, TestSuite, TestCase, TestStep, TestRun, TestRunLog, enums/
│       ├── exception/     ResourceNotFoundException, GlobalExceptionHandler, ErrorResponse
│       ├── repository/    *Repository (Spring Data JPA)
│       ├── selenium/      WebDriverFactory, StepExecutor, TestRunExecutor, ScreenshotService
│       └── service/       ProjectService, TestSuiteService, TestCaseService, TestRunService, mapper/
├── frontend/
│   └── src/
│       ├── api/           client.js (fetch wrapper)
│       ├── components/    StatusBadge, StepEditor, Layout
│       ├── pages/         ProjectsPage, ProjectDetailPage, TestCasePage, RunDetailPage
│       └── App.jsx, main.jsx
├── docs/
├── docker-compose.yml   (MySQL + Selenium + backend + nginx)
└── .github/workflows/ci.yml
```

## 4. REST API

Base: `http://localhost:8080/api`

| Method | Path | Mô tả |
|---|---|---|
| GET/POST | `/projects` | Danh sách / tạo project |
| GET/PUT/DELETE | `/projects/{id}` | Chi tiết / sửa / xóa |
| GET/POST | `/projects/{projectId}/suites` | Suite của project |
| GET/PUT/DELETE | `/suites/{id}` | |
| GET/POST | `/suites/{suiteId}/cases` | Test case của suite |
| GET/PUT/DELETE | `/cases/{id}` | Chi tiết (kèm steps) / sửa (thay toàn bộ steps) / xóa |
| POST | `/cases/{id}/runs` | Tạo run → **202** |
| GET | `/cases/{id}/runs` | Lịch sử run |
| GET | `/runs?limit=20` | Run gần nhất (dashboard) |
| GET | `/runs/{id}` | Trạng thái + logs |
| GET | `/runs/{id}/logs/{logId}/screenshot` | Ảnh PNG |
| POST | `/suites/{id}/runs` | Chạy mọi test case (có steps) trong suite → **202** + danh sách run |
| GET | `/runs/{id}/report.html` | Báo cáo HTML tự chứa (ảnh base64) |
| GET | `/runs/{id}/report.pdf` | Báo cáo PDF (A4) |
| GET | `/ai/status` | AI đã bật chưa + model đang dùng |
| POST | `/ai/generate-steps` | `{description, startUrl?, inspectPage?}` → bản nháp `{suggestedName, steps, warnings, model, pageInspected}` (không lưu DB) |
| GET | `/stats` | Tổng quan: số run theo trạng thái, pass rate, `avgDurationMs` |
| GET | `/stats/daily?days=14` | Số PASSED/FAILED/ERROR theo ngày (ngày trống = 0) |
| GET | `/stats/top-failing?limit=5` | Test case có nhiều run FAILED/ERROR nhất |

**Tạo test case**
```json
POST /api/suites/1/cases
{
  "name": "Login thành công",
  "startUrl": "https://the-internet.herokuapp.com/login",
  "steps": [
    {"action": "NAVIGATE", "inputValue": "https://the-internet.herokuapp.com/login"},
    {"action": "TYPE", "locatorType": "ID", "locatorValue": "username", "inputValue": "tomsmith"},
    {"action": "TYPE", "locatorType": "ID", "locatorValue": "password", "inputValue": "SuperSecretPassword!"},
    {"action": "CLICK", "locatorType": "CSS", "locatorValue": "button[type=submit]"},
    {"action": "ASSERT_TEXT", "locatorType": "ID", "locatorValue": "flash", "expectedValue": "You logged into a secure area!"}
  ]
}
```

**Chạy test**
```json
POST /api/cases/3/runs        → 202
{ "id": 12, "status": "PENDING", "testCaseId": 3, "createdAt": "2026-12-19T10:00:00" }

GET /api/runs/12
{
  "id": 12, "status": "FAILED", "testCaseId": 3, "testCaseName": "Login thành công",
  "totalSteps": 5, "passedSteps": 4, "durationMs": 5321,
  "errorMessage": "Step 5 ASSERT_TEXT: expected to contain 'abc' but was 'You logged into...'",
  "logs": [
    {"id": 51, "stepOrder": 1, "action": "NAVIGATE", "status": "PASSED", "message": "Opened ...", "durationMs": 1200, "hasScreenshot": false},
    {"id": 55, "stepOrder": 5, "action": "ASSERT_TEXT", "status": "FAILED", "message": "...", "durationMs": 300, "hasScreenshot": true}
  ]
}
```

**Lỗi** (GlobalExceptionHandler):
```json
{ "status": 404, "error": "Not Found", "message": "TestCase 99 not found", "timestamp": "...", "fieldErrors": null }
```

## 4b. Cấu hình qua biến môi trường

| Biến | Mặc định | Ý nghĩa |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | (trống = H2) | `mysql` để dùng MySQL |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | localhost:3306, root/root | Kết nối MySQL (profile `mysql`) |
| `SELENIUM_REMOTE_URL` | (trống = Chrome local) | vd. `http://selenium:4444` → dùng `RemoteWebDriver` |
| `EXECUTOR_POOL_SIZE` | 2 | Số run chạy song song; compose đặt Selenium `SE_NODE_MAX_SESSIONS` bằng giá trị này |
| `SCREENSHOT_DIR` | `./data/screenshots` | Nơi lưu ảnh (Docker: volume `screenshots`) |
| `GEMINI_API_KEY` | (trống = tắt AI) | Key Gemini API, chỉ đọc từ môi trường |
| `GEMINI_MODEL` | `gemini-3.5-flash-lite` | Model Gemini dùng để sinh steps |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173` | Origin FE được gọi API trực tiếp |

## 4c. Luồng AI sinh steps (Phase 4)

```
FE mô tả + startUrl ─▶ AiStepGenerator
                        ├─▶ PageInspector (jsoup): HTML → danh sách input/button/link + locator gợi ý
                        ├─▶ GeminiClient: system prompt + mô tả + danh sách phần tử, responseJsonSchema
                        └─▶ chuẩn hóa + StepValidator → step sai bị loại kèm cảnh báo
FE ◀─ bản nháp (không lưu) ─ người dùng duyệt → Thay thế / Thêm vào cuối → Lưu
```

## 5. Lộ trình 4 phase

| Phase | Nội dung | Commit gợi ý |
|---|---|---|
| **1. MVP** | CRUD project/suite/case/steps, chạy async Selenium headless, log từng step, FE tạo case + xem run | `feat(backend): entities`, `feat(api): CRUD`, `feat(engine): selenium async runner`, `feat(frontend): ...` |
| **2. Screenshot & Report** | Screenshot step lỗi (đã có ở MVP), endpoint `/stats`, dashboard Pass/Fail, export HTML report (Thymeleaf) / PDF (OpenPDF) | `feat(report): html export` |
| **3. Dockerize** | `Dockerfile` backend (multi-stage), `selenium/standalone-chrome` + `RemoteWebDriver` (`SELENIUM_REMOTE_URL`), MySQL, nginx cho FE, `docker-compose.yml` | `chore(docker): compose stack` |
| **4. AI sinh steps** | `POST /api/ai/generate-steps` gọi Gemini API với prompt + JSON schema các action → validate → FE preview rồi lưu | `feat(ai): generate steps from NL` |

Mẹo: mỗi phase nên có tag (`v0.1-mvp`, `v0.2-report`, ...) và cập nhật README kèm ảnh demo/GIF — nhà tuyển dụng xem README trước tiên.
