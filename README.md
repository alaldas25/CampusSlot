# CampusSlot — Smart Campus Classroom & Lab Booking System

**CampusSlot** is a campus space scheduling and academic timetable management platform built for **HODs**, **Faculty**, and **Students**. It runs both as a **Java / JavaFX desktop + embedded HTTP web portal** and as a **Vercel serverless web application** with zero external Node.js dependencies.

---

## Key Features

### Public Web Experience
- **Home**: Overview of campus space availability, room category previews, booking workflow, campus facilities, and policy FAQ.
- **Explore Rooms**: Search and filter **30 campus spaces** by category, room code, or advance booking window with grid/list toggle and pagination.
- **Room Details**: Facility tags, campus photography, preset & custom **12-hour (`AM`/`PM`)** time pickers, interactive monthly availability calendar synced with the date field, and live conflict checking (for signed-in users).
- **My Bookings**: Publicly reachable status summary, Today's Bookings, and Past 1-Month History with status filters (`Accepted`, `Pending`, `Cancelled`), search, pagination, and booking detail modals.
- **How It Works**: Step-by-step scheduling workflow and role-based policy reference.
- **Theme Switcher**: Switch between **Velvet Obsidian Black & Crimson** (default) and **Light Crimson** themes from the public header or dashboard topbar.

### Role-Based Dashboards (HOD · Faculty · Student)
- **HOD**:
  - View profile and live calendar clock.
  - Check room availability and confirm bookings directly.
  - Review pending student requests (approve or cancel custom bookings).
  - Cancel non-timetable bookings and inspect upcoming campus events.
- **Faculty**:
  - Check room availability and confirm bookings directly up to **5 days** ahead.
  - Manage/cancel custom bookings (weekly timetable slots remain protected).
  - View assigned courses from the course catalog and inspect upcoming campus events.
- **Student**:
  - Check room availability and submit room requests up to **3 days** ahead for HOD approval (`Pending` -> `Accepted` / `Cancelled`).
  - Inspect enrolled mandatory courses (`9` courses seeded) and search courses by name or post-conditions (`AP_Project.csv` & `Post_Conditions.csv`).
  - Register non-conflicting **Elective** courses (`PEC-IT-501B — Artificial Intelligence`) with automatic timetable clash detection.
  - Track Today's Bookings, Past 1-Month History, and Campus Events.

---

## Campus Spaces & Scheduling Rules

| Category | Room Codes | Count | Advance Limit |
|---|---|---:|---|
| **Seminar Room** | `SR 1` | 1 | Up to **1 month** ahead (all roles) |
| **Building 1 Smart Classrooms** | `LH 111`–`LH 113`, `LH 121`–`LH 123`, `LH 131`–`LH 133` | 9 | Student: **3 days** · Faculty: **5 days** · HOD: **Unlimited** |
| **Building 2 Classrooms** | `LH 231`–`LH 236` | 6 | Student: **3 days** · Faculty: **5 days** · HOD: **Unlimited** |
| **Computer Laboratories** | `LB 1`–`LB 14` | 14 | Student: **3 days** · Faculty: **5 days** · HOD: **Unlimited** |

- **Operating Hours**: `09:00 AM` to `05:30 PM` (`09:00–17:30`).
- **Today Slot Guard**: Bookings for today's date must start in the future (timezone defaults to `Asia/Kolkata`).
- **Clash Prevention**: Checks overlap against both weekly academic timetable entries and custom date-specific reservations.
- **Timetable Protection**: Weekly academic timetable entries (`Booked By: As Per TimeTable`) cannot be cancelled.
- **Expired Request Pruning**: Pending student requests whose slot date is `>= 5` days in the past are automatically pruned.

---

## Tech Stack

- **Desktop & Java Web Server**: Java 8 (`OpenJDK 1.8`), JavaFX, `com.sun.net.httpserver.HttpServer`, Java serialization (`src/*List`, `src/BookingHistoryList`, `src/Monsoon2017_Course_info`).
- **Web Frontend**: Vanilla HTML5, CSS3 custom properties (`src/web/styles.css`), ES5-compatible SPA JavaScript (`src/web/app.js`), SVG icons, and static campus imagery (`Images/`).
- **Vercel Serverless Runtime**: Zero-dependency Node.js (`>=18.0.0`) serverless function (`api/index.js`) with stateless HMAC-SHA256 `CBS_SESSION` cookies and optional Upstash Redis / Vercel KV REST persistence.

---

## Project Structure

```text
CampusSlot/
├── api/
│   ├── index.js                 # Vercel serverless REST API entry (/api/*)
│   ├── _lib/
│   │   ├── rules.js             # Shared room catalog, time/date parsing, clash & advance rules
│   │   └── store.js             # CSV loader, HMAC sessions, KV/Redis & /tmp state store
│   └── _data/                   # Bundled CSV copies for serverless runtime
├── public/                      # Synced static build output for Vercel (from src/web & Images)
├── scripts/
│   ├── sync-public.mjs          # Copies src/web/* -> public/, Images/* -> public/images/, CSVs -> api/_data/
│   ├── dev-server.mjs           # Local Node.js Vercel preview server (port 3000)
│   └── verify-vercel.mjs        # End-to-end Vercel Node API & cold-start test suite
├── src/
│   ├── RoomBooking.java         # JavaFX desktop app & domain model (Main + WebPortal bootstrap)
│   ├── WebPortal.java           # Embedded Java HTTP server (static assets + /api/* routes on port 8080)
│   ├── apple-ui.css             # JavaFX desktop stylesheet
│   ├── AP_Project.csv           # Weekly course schedule & metadata (10 courses)
│   ├── Post_Conditions.csv      # Course codes, instructors & learning outcomes
│   └── web/
│       ├── index.html           # SPA shell & accessibility mount points
│       ├── styles.css           # Design tokens, dark/light themes & responsive breakpoints
│       └── app.js               # Client router, landing UI, dashboards, calendar & API client
├── Images/                      # Campus visuals & JavaFX icons (copied to public/images/)
├── vercel.json                  # Vercel build command, output dir, cache headers & /api rewrites
├── package.json                 # Node scripts (build, dev, test:vercel)
├── .env.example                 # Environment variable template for Vercel deployment
└── approjectoption-1-classroomroombookingsystem_14067.pdf
```

---

## Getting Started Locally

### Option 1: JavaFX Desktop + Embedded Web Portal (Port `8080`)

Requires **JDK 8** (with JavaFX, e.g., OpenJDK 8 / Liberica / Oracle JDK 8).

```powershell
# Compile Java sources into ./bin
javac -d bin src\*.java

# Launch the JavaFX Desktop UI alongside the embedded Web Portal (http://localhost:8080)
java -cp bin RoomBooking

# Or run the headless Java HTTP server only (default port 8080)
java -cp bin WebPortal 8080
```

### Option 2: Vercel Node.js Local Preview (Port `3000`)

Requires **Node.js `>= 18.0.0`**.

```powershell
# Sync src/web/*, Images/*, and CSV data into public/ and api/_data/
node scripts/sync-public.mjs

# Run full-stack Vercel API verification tests
node scripts/verify-vercel.mjs

# Start local preview server on http://localhost:3000
node scripts/dev-server.mjs
```

---

## Deploying to Vercel

1. Push your repository to GitHub (or deploy via Vercel CLI `npx vercel --prod`).
2. Import the repository on **Vercel** (`https://vercel.com/new`):
   - **Framework Preset**: `Other` (`vercel.json` is automatically applied).
   - **Build Command**: `node scripts/sync-public.mjs`
   - **Output Directory**: `public`
3. Configure **Environment Variables** in Vercel Project Settings (see `.env.example`):

| Variable | Required | Description |
|---|---|---|
| `AUTH_SECRET` | Recommended | Secret string used to sign `CBS_SESSION` cookies (`HMAC-SHA256`). |
| `PORTAL_TZ` | Optional | Campus timezone for date/today checks (defaults to `Asia/Kolkata`). |
| `KV_REST_API_URL` / `KV_REST_API_TOKEN` | Optional | Vercel KV / Upstash Redis REST credentials (`UPSTASH_REDIS_REST_*` also supported) for durable persistence across cold starts and multiple serverless instances. |
| `SEED_ACCOUNTS_JSON` | Optional | JSON array of initial `HOD`, `Faculty`, or `Student` accounts to seed on cold boot. |

> **Serverless Persistence Note**: Without Vercel KV / Upstash Redis configured, Vercel falls back to `/tmp` + in-memory storage, which resets when serverless containers recycle. Signed `CBS_SESSION` cookies rehydrate authenticated profile sessions automatically, while long-term booking/account persistence across cold starts requires connecting Redis/KV.

---

## REST API Endpoints

All endpoints are served identically by both [WebPortal.java](src/WebPortal.java) and [api/index.js](api/index.js):

- **System & Metadata**: `GET /api/health`, `GET /api/meta`
- **Authentication**: `GET /api/me`, `POST /api/login`, `POST /api/signup`, `POST /api/logout`
- **Rooms & Bookings**: `POST /api/rooms/availability`, `POST /api/rooms/book`, `GET /api/bookings`, `POST /api/bookings/cancel`
- **HOD Request Queue**: `GET /api/requests`, `POST /api/requests/accept`, `POST /api/requests/cancel`
- **History & Events**: `GET /api/bookings/today`, `GET /api/bookings/history`, `GET /api/events`
- **Courses**: `GET /api/faculty/courses`, `GET /api/student/courses`, `GET /api/courses/search?q=`, `POST /api/student/register`

### Scope Notes
Self-service Forgot/Reset Password, Google OAuth, Admin Room/User CRUD, and CSV/PDF report exports are not implemented in the backend (`WebPortal.java` / `api/index.js`). Password resets are handled through the Campus Admin office.

---

## Original Project Reference

- Base coursework specification: [approjectoption-1-classroomroombookingsystem_14067.pdf](approjectoption-1-classroomroombookingsystem_14067.pdf) (original CSE201 JavaFX coursework problem statement).
