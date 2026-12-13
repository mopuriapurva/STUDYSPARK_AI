# StudySpark — Smart Student Productivity Application

**Tagline:** *Plan Smart. Study Better. Achieve More.*

StudySpark is a production-oriented, full-stack academic productivity and learning platform with two frontend clients (**Flutter Mobile** and **React.js Web**) communicating with a single centralized **Spring Boot** backend and **SQLite** database.

---

## Architecture

```
Flutter Mobile Application (mobile/)
        │
        │ REST API (JWT Auth)
        ▼
Spring Boot Backend (backend/) ──► Google Gemini / External AI API (backend/.env)
        │
        │ Spring Data JPA / Hibernate + Flyway
        ▼
Centralized SQLite Database (database/studyspark.db)
        ▲
        │ REST API (JWT Auth)
React Web Application (web/)
```

### Key Features
- **Authentication & User Management:** Signup, Login (JWT + BCrypt), Forgot Password, OTP Verification, Reset Password, Profile & Edit Profile, Multi-language (English, Telugu, Hindi), Dark/Light Theme.
- **Dashboard & My Day:** Productivity score, daily study goal progress, study streaks, today's tasks, upcoming classes, upcoming exams, quick actions, global search, and notifications.
- **Tasks & Assignments:** Full CRUD, priorities, categories, due date picker, search/filtering, overdue & completed views, delete confirmation, and gamified XP rewards.
- **Notes & Knowledge Base:** Rich notes, pin/unpin, search, tags, Voice-to-Notes (Web), Handwriting sketch canvas (Web), PDF upload & text extraction (Apache PDFBox).
- **Subjects & Syllabus Tracker:** Subjects, chapters, syllabus topic completion, and progress percentages.
- **Timetable & Exam Planner:** Weekly class schedule (day & time pickers), today's classes, exam planner with date picker, and readiness tracker.
- **Focus & Pomodoro Garden:** Custom Pomodoro timer, short/long breaks, fullscreen Focus Mode, distraction tracking, Focus Tree growth & Virtual Garden.
- **Flashcards & Quizzes:** Interactive SM-2 spaced repetition flashcards (flip + Again/Good/Easy), timed quizzes, mock tests, and detailed answer review.
- **AI Suite (Backend-proxied):** AI Doubt Solver (text + image), AI Quiz Generator, AI Mock Test Generator, Chat with PDF, and AI Study Assistant with structured Markdown rendering.
- **Analytics, Attendance, Goals & Study Groups:** Weekly/monthly study graphs (Recharts), attendance percentage calculator, academic marks tracker, daily/weekly/monthly goals, achievement badges, global leaderboard, and study groups with invite codes & discussion feeds.

---

## Project Structure

```
StudySpark/
├── backend/          # Spring Boot 3.4.5 (Java 21, Maven, SQLite, Flyway, JWT, OpenAPI)
├── web/              # React 19 + TypeScript + Vite + Tailwind CSS + Recharts
├── mobile/           # Flutter 3 + Material Design 3 + Provider + Dio + Secure Storage
├── database/
│   ├── migrations/        # V1__init_schema.sql
│   └── documentation/     # SCHEMA.md
├── docs/             # TESTING.md
├── Selenium/         # Selenium test case generator & Excel workbook
├── Appium/           # Appium mobile test case generator & Excel workbook
├── LoadTesting/      # Baseline & Load test case generator & Excel workbook
├── SecurityTesting/  # Vulnerability & API security test case generator & Excel workbook
└── README.md
```

---

## Required Software & How to Download

Install the following tools before running StudySpark:

| Software | Minimum Version | Official Download Link | Verify Installation |
|---|---|---|---|
| **Java JDK (Temurin)** | Java 21 (LTS) | https://adoptium.net/temurin/releases/?version=21 | `java -version` |
| **Apache Maven** | 3.9+ | https://maven.apache.org/download.cgi | `mvn -version` |
| **Node.js & npm** | Node 20+ (LTS) | https://nodejs.org/en/download | `node -v` and `npm -v` |
| **Flutter SDK** | 3.24+ (Dart 3.5+) | https://docs.flutter.dev/get-started/install | `flutter doctor` |
| **Android Studio & SDK** | Latest | https://developer.android.com/studio | `adb version` |
| **Python & pip** *(for QA Excel reports)* | Python 3.10+ | https://www.python.org/downloads/ | `python --version` |
| **Git** *(optional)* | Latest | https://git-scm.com/downloads | `git --version` |

### Additional Setup Notes (Windows)
1. **Java & Maven:** Add `JAVA_HOME` (pointing to JDK 21) and Maven's `bin/` directory to your System `PATH`.
2. **Flutter & Android:** Install Android Studio, open **SDK Manager**, and install **Android SDK Platform** + **Android SDK Platform-Tools** (`adb`). Run `flutter doctor` to confirm there are no missing Android licenses (`flutter doctor --android-licenses`).
3. **Python `openpyxl` (for Excel test case workbooks):**
   ```powershell
   pip install openpyxl
   ```
4. **Google AI Studio API Key (for AI features):**
   - Get a free API key from https://aistudio.google.com/apikey.

---

## Configuration (`backend/.env`)

Create or edit `backend/.env` to configure your AI provider (never commit `.env` to Git):

```env
AI_API_KEY=your_google_ai_studio_api_key
AI_PROVIDER=gemini
AI_MODEL=gemini-3.5-flash-lite
```

*(If `AI_API_KEY` is left empty, the rest of StudySpark works normally and AI endpoints return a clear HTTP `503` configuration error.)*

---

## How to Run the Application

Open **3 separate terminals** from the `StudySpark/` root directory:

### 1. Start the Centralized Spring Boot Backend
```powershell
cd backend
mvn spring-boot:run
```
- Backend API runs on `http://localhost:8080`
- Swagger / OpenAPI UI: `http://localhost:8080/swagger-ui.html`
- Health check: `http://localhost:8080/api/health`
- SQLite database is automatically created and migrated by Flyway at `database/studyspark.db`.

### 2. Start the React Web Application
```powershell
cd web
npm install
npm run dev
```
- Web app runs on `http://localhost:5173`

### 3. Run the Flutter Mobile Application
```powershell
cd mobile
flutter pub get
```
- **On a Physical Android Phone (USB Debugging enabled):**
  1. Forward port `8080` over USB so the phone reaches your PC's backend via `localhost:8080`:
     ```powershell
     adb reverse tcp:8080 tcp:8080
     ```
  2. Run the app:
     ```powershell
     flutter run
     ```
- **On an Android Emulator:**
  - Simply run `flutter run`. `ApiClient` automatically detects `http://localhost:8080/api` (USB) or `http://10.0.2.2:8080/api` (Emulator).
- **Over Wi-Fi (without USB):**
  - Tap the **Server** button at the bottom of the Mobile Login screen and enter `http://<YOUR_PC_IP>:8080/api`, then tap **Test** and **Save**.

---

## Running Automated Tests & Generating QA Workbooks

### Application Tests & Builds
```powershell
# Backend integration tests (Spring Boot + SQLite + Flyway)
cd backend; mvn test

# Web TypeScript & production build check
cd web; npm run build

# Mobile static analysis & widget tests
cd mobile; flutter analyze; flutter test
```

### Generate Excel Test Case Workbooks (300+ Cases Each)
```powershell
python Appium/appium_test_cases.py
python LoadTesting/load_test_cases.py
python SecurityTesting/security_test_cases.py
```

---

## Environment Variables (Backend)
| Variable | Default | Description |
|---|---|---|
| `SERVER_PORT` | `8080` | Backend HTTP port |
| `DB_PATH` | `../database/studyspark.db` | Path to centralized SQLite DB |
| `JWT_SECRET` | Dev secret | 256-bit+ HMAC secret for JWT |
| `AI_API_KEY` | *(empty)* | Google AI Studio or OpenAI-compatible API key |
| `AI_PROVIDER` | `openai` | `gemini` for Google AI Studio or `openai` |
| `AI_API_URL` | `https://api.openai.com/v1/chat/completions` | Used when `AI_PROVIDER=openai` |
| `AI_MODEL` | `gpt-4o-mini` | Model name (e.g. `gemini-2.5-flash`) |
