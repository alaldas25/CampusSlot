# CampusSlot — Smart Campus Classroom & Laboratory Booking System

**CampusSlot** is a dual-runtime academic space scheduling, live conflict-checking, and course timetable management platform designed for **HODs**, **Faculty**, and **Students**.

It runs seamlessly in two environments backed by a shared web frontend (`src/web/`) and identical API contracts:
1. **Desktop + Embedded Web Portal (Java 8 / JavaFX)**: Desktop application in [src/RoomBooking.java](src/RoomBooking.java) with an embedded HTTP REST + static server in [src/WebPortal.java](src/WebPortal.java) listening on port `8080`.
2. **Cloud / Serverless Web Portal (Vercel + Node.js)**: Zero-dependency Node.js serverless backend in [api/index.js](api/index.js) paired with static edge assets synced into `public/` via [vercel.json](vercel.json).

---

## Table of Contents

- [Architecture Overview](#architecture-overview)
- [Roles & Feature Matrix](#roles--feature-matrix)
- [Campus Spaces Inventory](#campus-spaces-inventory)
- [Course Catalog & Seeded Timetable](#course-catalog--seeded-timetable)
- [Validation, Scheduling & Conflict Rules](#validation-scheduling--conflict-rules)
- [Frontend SPA Routes & UI/UX System](#frontend-spa-routes--uiux-system)
- [REST API Reference](#rest-api-reference)
- [Project Structure](#project-structure)
- [Local Setup & Running](#local-setup--running)
- [Deploying to Vercel & GitHub](#deploying-to-vercel--github)
- [Environment Variables & Persistence](#environment-variables--persistence)
- [Scope & Known Limitations](#scope--known-limitations)

---

## Architecture Overview

```mermaid
flowchart LR
    U["Browser Client (SPA: src/web/)"] -->|"Local: http://localhost:8080"| J["WebPortal.java (HttpServer)"]
    U -->|"Cloud: *.vercel.app / localhost:3000"| V["Vercel Edge CDN + api/index.js"]
    J --> JFX["RoomBooking.java (JavaFX Desktop & Serialized Files)"]
    J --> CSV1["src/AP_Project.csv & Post_Conditions.csv"]
    V --> R["api/_lib/rules.js & store.js"]
    R --> CSV2["api/_data/*.csv"]
    R --> KV["Upstash Redis / Vercel KV (Optional) or /tmp Fallback"]
```

Both servers expose the exact same `/api/*` endpoints and serve the identical single-page application (`index.html`, `styles.css`, `app.js`, and campus imagery from `Images/`), so behavior stays consistent across local Java desktop usage and hosted Vercel deployments.

---

## Roles & Feature Matrix

| Capability | Public / Guest | Student | Faculty | HOD |
|---|:---:|:---:|:---:|:---:|
| Landing, Explore Rooms (`30` spaces), Room Details | Yes | Yes | Yes | Yes |
| Public My Bookings overview & How It Works guide | Yes | Yes | Yes | Yes |
| Live Availability / Slot Conflict Check (`POST /api/rooms/availability`) | Prompted to Sign In | Yes | Yes | Yes |
| Submit Custom Room Request (`Pending` for HOD review) | No | Up to 3 days ahead | Auto-accepted | Auto-accepted |
| Instant Confirmed Room Booking (`Accepted`) | No | No | Up to 5 days ahead | Yes |
| Book Seminar Hall (`SR 1`) up to 1 Month Ahead | No | Request (up to 1 mo) | Confirmed (up to 1 mo) | Confirmed (up to 1 mo) |
| Approve or Cancel Student Pending Requests | No | No | No | Yes |
| Cancel Non-Timetable Confirmed Bookings | No | No | Yes | Yes |
| View Enrolled Mandatory Courses (`9` seeded) | No | Yes | No | No |
| Search Courses & Register Non-Conflicting Electives | No | Yes | No | No |
| View Faculty Assigned Courses | No | No | Yes | No |
| Today's Bookings, 1-Month History & Campus Events | No | Yes | Yes | Yes |

---

## Campus Spaces Inventory

CampusSlot manages **30 campus spaces** organized across four categories (`GET /api/meta`):

| Category Filter | Room Codes | Count | Capacity | Building / Wing | Typical Facilities |
|---|---|---:|---:|---|---|
| **Seminar Room (SR 1)** | `SR 1` | 1 | 120 | Main Academic Block (Ground Level) | Auditorium Seating, Stage & Podium, AV Projector, Sound System |
| **Building 1 Smart Classrooms** | `LH 111`, `LH 112`, `LH 113`, `LH 121`, `LH 122`, `LH 123`, `LH 131`, `LH 132`, `LH 133` | 9 | 60 | Building 1 (Academic Block 1) | Smart Display, Digital Podium, Projector, Campus Wi-Fi |
| **Building 2 Classrooms** | `LH 231`, `LH 232`, `LH 233`, `LH 234`, `LH 235`, `LH 236` | 6 | 60 | Building 2 (Academic Floor 2) | Projector & Screen, Whiteboard, Lecture Audio, Wi-Fi Access |
| **Labs (LB 1 - LB 14)** | `LB 1` through `LB 14` | 14 | 30 | Computing Block (Lab Wing) | Desktop Workstations, Campus LAN, Projector Display, Lab Power Backup |

### Preset 12-Hour Time Slots
Available in both the **Room Details** view and the **Step-by-Step Room Booking** workflow:
- `09:00 AM – 10:30 AM`
- `10:30 AM – 12:00 PM`
- `12:00 PM – 01:30 PM`
- `02:00 PM – 03:30 PM`
- `03:30 PM – 05:30 PM`

*(Users can also enter custom start and end times in `hh:mm` + `AM`/`PM` format.)*

---

## Course Catalog & Seeded Timetable

Loaded from [src/AP_Project.csv](src/AP_Project.csv) and [src/Post_Conditions.csv](src/Post_Conditions.csv) (10 courses total: **9 Mandatory** + **1 Elective**):

| Code | Course Name | Type | Credits | Acronym | Instructor |
|---|---|---|---:|---|---|
| `PCC-CS-503` | Object Oriented Programming | Mandatory | 4 | `OOP` | Olivia Jana (OJ) |
| `PCC-CS-502` | Operating System | Mandatory | 4 | `OS` | Ratul Kumar Majumdar (RKM) |
| `PEC-IT-501B` | Artificial Intelligence | Elective | 4 | `AI` | Ramiz Raja (RR) |
| `PCC-CS-501` | Compiler Design | Mandatory | 4 | `CD` | Kamini Kanchan (KK) |
| `ESC-501` | Software Engineering | Mandatory | 4 | `SE` | Bidisha Roy (BR) |
| `HSMC-501` | Introduction to Industrial Management | Mandatory | 3 | `IIM` | Saswata Mukherjee (SM) |
| `MC-CS 501` | Constitution of India | Mandatory | 0 | `CoI` | Aarif Ansari (AA) |
| `PCC-CS-592` | Operating System Lab | Mandatory | 2 | `OSL` | Ratul Kumar Majumdar (RKM) |
| `PCC-CS-593` | Object Oriented Programming Lab | Mandatory | 2 | `OOPL` | Olivia Jana (OJ) |
| `ESC-591` | Software Engineering Lab | Mandatory | 2 | `SEL` | Bidisha Roy (BR) |

---

## Validation, Scheduling & Conflict Rules

All validation rules are enforced identically on both the Java backend (`RoomBooking.java` / `WebPortal.java`) and Node serverless backend (`api/_lib/rules.js`):

1. **Operating Hours**: All bookings and room requests must start at or after `09:00 AM` (`540` mins) and end at or before `05:30 PM` (`1050` mins).
2. **12-Hour Input Validation**: Times accept `hh:mm` (`1–12` hours, `00–59` minutes) with `AM` or `PM`; end time must be strictly after start time.
3. **Past Date & Today Future Guard**:
   - Dates accept `yyyy-MM-dd` or `dd-MM-yyyy` and cannot precede today (`PORTAL_TZ`, default `Asia/Kolkata`).
   - If booking for today, the start time must be strictly after the current campus clock time.
4. **Advance Window Caps**:
   - **Seminar Room (`SR 1`)**: Up to **1 month** ahead (`date.plusMonths(1)`) for all roles.
   - **Students**: Up to **3 days** ahead for classrooms and labs.
   - **Faculty**: Up to **5 days** ahead for classrooms and labs.
   - **HOD**: No 3/5-day cap on classrooms and labs (`SR 1` 1-month cap still applies).
5. **Slot Overlap Check**: Compares `(startMins < existingEnd && endMins > existingStart)` for matching room code + weekday (weekly timetable slots where `date == null` apply every week) or exact date (`dd-MM-yyyy`).
6. **Timetable Protection**: Entries where `date == null` (`bookedBy: "As Per TimeTable"`) return `canCancel: false` and are skipped/rejected by cancellation handlers.
7. **Automatic Request Pruning**: Student requests in the HOD queue whose scheduled slot date is `>= 5` days old are pruned automatically during `GET /api/requests` and approval/cancellation actions.
8. **Course Registration Conflicts**: Students receive mandatory courses automatically at sign-up. Only courses whose type contains `Elective` can be registered via `POST /api/student/register`, and registrations colliding with any already enrolled or co-selected course day/time window return `409 Conflict`.
9. **Sign-Up Validation**:
   - Email must match `^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$` and be unique across HOD, Faculty, and Student lists (`409` on duplicate).
   - **Students** require numeric `rollNo`, `program` (`B.Tech`, `M.Tech`, `Ph.D`, `MBA`, `BBA`, `BCA`, `Diploma`), and `branch` (`CSE`, `CST`, `IT`, `CSE AI&ML`, `Mechanical`, `Civil`, `ECE`, `EEE`).
   - **HOD** and **Faculty** require a non-empty `idNo`.

---

## Frontend SPA Routes & UI/UX System

The client application ([src/web/app.js](src/web/app.js)) uses hash routing synced with browser `popstate` and `hashchange` history:

- `#home` — Landing page with campus hero, dynamic `/api/meta` space counts, interactive category directory preview, featured spaces, workflow overview, facilities, and policy FAQ.
- `#explore-rooms` — Searchable/filterable catalog of all 30 spaces with Grid/List toggle, advance-window filtering, skeleton loaders, and pagination.
- `#room-<code >` — Individual space details, campus imagery gallery (`/images/BCET.png`, `/images/img.jpg`), interactive inline monthly calendar (`#rd-calendar`) synchronized two-way with `#rd-date` (disabling past days), preset slot chips, custom 12-hr inputs, and live conflict check.
- `#my-bookings` — Accessible booking tracking page showing Today's Bookings, Past 1-Month History, status filters, search, and detail modals.
- `#how-it-works` — 3-step booking guide and role-based scheduling rules table.
- `#signin` & `#signup` — Split-panel authentication views with campus imagery, password visibility toggles, and dynamic role-specific sign-up fields.
- `#dashboard` — Authenticated workspace featuring desktop sidebar (`>= 1024px`), tablet horizontal pill nav (`768px–1023px`), mobile bottom tabbar (`<= 639px`) with stacked card tables, live calendar modal, and back-stack tab history (`dash-back-btn`).

### Theme & Accessibility Highlights
- **Dual Theme Support**: Managed via `applyTheme()` in `app.js` using `localStorage` (`campusSlotTheme`), defaulting to **Velvet Obsidian & Crimson** (`#08090C` / `#111217` surfaces with `#DC2626` crimson actions) and toggleable to **Light Crimson** (`#FAF9F8` / `#FFFFFF` with `#B91C1C`) without CSS-class drift.
- **Accessibility**: `Skip to content` link, `aria-live="polite"` toast container (`#toast-root`), `:focus-visible` keyboard outlines, modal dialogs (`#modal-root`), semantic badges (`Accepted`, `Pending`, `Cancelled`), and `@media (prefers-reduced-motion: reduce)` support.

---

## REST API Reference

Authentication supports either the HTTP-only `CBS_SESSION` cookie or the `X-Session-Token` request header.

| Method | Endpoint | Auth / Role | Purpose |
|---|---|---|---|
| `GET` | `/api/health` | Public | Health check -> `{"ok":true}` |
| `GET` | `/api/meta` | Public | Roles, programs, branches, and categorized room lists (`30` rooms) |
| `GET` | `/api/me` | Signed In | Returns current user profile or `401` |
| `POST` | `/api/login` | Public | Authenticates `{ email, password }` across HOD/Faculty/Student; sets `CBS_SESSION` + returns `{ token, user }` |
| `POST` | `/api/signup` | Public | Registers `{ name, email, password, confirmPassword, userType, idNo | program, branch, rollNo }` |
| `POST` | `/api/logout` | Any | Clears `CBS_SESSION` cookie and active session |
| `POST` | `/api/rooms/availability` | Signed In | Checks `{ date, room, startTime, startAmPm, endTime, endAmPm }` against timetable + reservations |
| `POST` | `/api/rooms/book` | Signed In | Books immediately (HOD/Faculty -> `Accepted`) or queues request (Student -> `Pending`) with `{ purpose, audience }` |
| `GET` | `/api/bookings` | HOD / Faculty | Lists timetable slots + custom bookings with `canCancel` flag |
| `POST` | `/api/bookings/cancel` | HOD / Faculty | Cancels custom bookings by `{ indices: [...] }`; updates booking history status to `Cancelled` |
| `GET` | `/api/requests` | HOD only | Lists pending student requests (auto-pruning stale requests `>= 5` days old) |
| `POST` | `/api/requests/accept` | HOD only | Approves `{ indices: [...] }`, moves entries to confirmed bookings, updates history to `Accepted` |
| `POST` | `/api/requests/cancel` | HOD only | Rejects/cancels `{ indices: [...] }`, updates history to `Cancelled` |
| `GET` | `/api/bookings/today` | Signed In | User's reservations & updates for today |
| `GET` | `/api/bookings/history` | Signed In | User's reservation history for the past 1 month |
| `GET` | `/api/faculty/courses` | Faculty only | Courses matched by faculty instructor name |
| `GET` | `/api/student/courses` | Student only | Student's enrolled mandatory + elective courses |
| `GET` | `/api/courses/search?q=` | Student only | Searches catalog by course name or syllabus post-conditions; includes `elective`, `registered`, and `conflict` flags |
| `POST` | `/api/student/register` | Student only | Registers non-conflicting electives by `{ courseNames: [...] }` (`409` on clash or duplicate) |
| `GET` | `/api/events` | Signed In | Lists all custom date-specific booked campus events |

---

## Project Structure

```text
CampusSlot/
├── api/
│   ├── index.js                 # Vercel serverless REST router & handlers
│   ├── _lib/
│   │   ├── rules.js             # Rooms, timezone dates, 12h time parser, clash & advance validators
│   │   └── store.js             # CSV loader, HMAC-SHA256 sessions, Upstash KV / tmp store
│   └── _data/
│       ├── AP_Project.csv       # Serverless copy of weekly schedule CSV
│       └── Post_Conditions.csv  # Serverless copy of syllabus/instructor CSV
├── public/                      # Build output served by Vercel CDN (synced from src/web & Images)
│   ├── index.html
│   ├── styles.css
│   ├── app.js
│   └── images/
├── scripts/
│   ├── sync-public.mjs          # Build step copying src/web/*, Images/*, and src/*.csv
│   ├── dev-server.mjs           # Local HTTP preview mimicking Vercel static + /api routing
│   └── verify-vercel.mjs        # Automated full-stack verification test suite
├── src/
│   ├── RoomBooking.java         # JavaFX desktop UI, domain classes, CSV & binary serialization
│   ├── WebPortal.java           # Embedded HTTP server for local static + /api/* endpoints
│   ├── apple-ui.css             # Desktop JavaFX styling
│   ├── AP_Project.csv           # Master course timetable & credits CSV
│   ├── Post_Conditions.csv      # Master course code, instructor & outcomes CSV
│   └── web/
│       ├── index.html           # SPA entry document
│       ├── styles.css           # Design system CSS variables, dark/light themes, responsive layouts
│       └── app.js               # Client router, landing, explore/details, calendar, dashboards
├── Images/                      # Campus photos (BCET.png, img.jpg) & JavaFX UI icons
├── vercel.json                  # Vercel build config, cache headers, function includes & rewrites
├── package.json                 # Node scripts (build, dev, test:vercel) and engine (>=18.0.0)
├── .env.example                 # Environment variable template for Vercel
├── .vercelignore                # Excludes Java binaries/sources & PDF from Vercel uploads
└── approjectoption-1-classroomroombookingsystem_14067.pdf
```

---

## Local Setup & Running

### Option 1: JavaFX Desktop + Embedded Web Portal (Port `8080`)

**Prerequisites**: **JDK 8** with JavaFX (`OpenJDK 1.8` / `Oracle JDK 8` / `Liberica JDK 8 Full`).

```powershell
# 1. Compile Java sources into ./bin
javac -d bin src\*.java

# 2. Run the JavaFX Desktop App + embedded HTTP Web Portal (http://localhost:8080)
java -cp bin RoomBooking

# Or start only the headless Java HTTP server on a custom port
java -cp bin WebPortal 8080
```

> Local Java state persists to binary serialized files inside `./src/` (`AdminList`, `FacultyList`, `StudentList`, `RoomBookedList`, `RoomRequestList`, `BookingHistoryList`, and `Monsoon2017_Course_info`). These runtime files are excluded from Git tracking in `.gitignore`.

### Option 2: Vercel Node.js Local Preview & Verification (Port `3000`)

**Prerequisites**: **Node.js `>= 18.0.0`** (zero `npm install` packages needed).

```powershell
# 1. Sync frontend assets and CSV data into ./public and ./api/_data
node scripts/sync-public.mjs

# 2. Run the automated full-stack test suite (assets, all roles, booking limits, approvals, cold-start auth)
node scripts/verify-vercel.mjs

# 3. Run local Vercel-equivalent server at http://localhost:3000
node scripts/dev-server.mjs
```

*(Note: You can also invoke `npm run build`, `npm run test:vercel`, or `npm run dev` — on Windows PowerShell where script execution policy restricts `npm.ps1`, use `npm.cmd run ...` or `node scripts/...` directly.)*

---

## Deploying to Vercel & GitHub

1. Push your repository to GitHub (`git@github.com:alaldas25/CampusSlot.git`):
   ```powershell
   git add .
   git commit -m "chore: update CampusSlot project"
   git push origin main
   ```
2. Go to [https://vercel.com/new](https://vercel.com/new) and import `alaldas25/CampusSlot`.
3. Keep **Framework Preset** as **Other** — [vercel.json](vercel.json) automatically sets:
   - `buildCommand`: `node scripts/sync-public.mjs`
   - `outputDirectory`: `public`
   - `functions`: bundles `api/_data/**` into `api/index.js`
   - `rewrites`: routes `/api` and `/api/*` requests to `/api/index.js`
4. Add environment variables in **Project Settings -> Environment Variables**, then click **Deploy** (or deploy via `npx vercel --prod`).

---

## Environment Variables & Persistence

Refer to [.env.example](.env.example):

| Variable | Required | Default | Description |
|---|---|---|---|
| `AUTH_SECRET` | Recommended | Derived from Vercel project/URL env | Secret key used for `HMAC-SHA256` signing of `CBS_SESSION` cookies (`SESSION_SECRET` also accepted). |
| `PORTAL_TZ` | Optional | `Asia/Kolkata` | IANA timezone used when evaluating "today" and future slot times on UTC serverless containers. |
| `KV_REST_API_URL` & `KV_REST_API_TOKEN` | Optional | Empty | Connects Vercel KV / Upstash Redis REST (`UPSTASH_REDIS_REST_URL` & `UPSTASH_REDIS_REST_TOKEN` also supported) for persistent bookings, requests, history, and users across all serverless instances. |
| `SEED_ACCOUNTS_JSON` | Optional | Empty | JSON array of initial accounts (`name`, `email`, `password`, `userType`, plus `idNo` or `program`/`branch`/`rollNo`) seeded on boot. |

> **Important Persistence Note for Vercel**:
> When Redis/KV variables are **not** configured, `api/_lib/store.js` stores mutations in memory and `/tmp/campusslot-state.json`. While `CBS_SESSION` HMAC cookies keep user identity signed across lambda instances via `rehydrateSessionUserIfMissing()`, bookings and newly created requests reset when serverless instances are recycled or cold-started. Attach **Upstash Redis / Vercel KV** for durable production persistence.

---

## Scope & Known Limitations

- **Authentication & Recovery**: Self-service Forgot/Reset Password and Google OAuth are not implemented in `WebPortal.java` or `api/index.js`; password resets are handled by the Campus Admin office.
- **Administration & Exports**: Dedicated Admin Room CRUD, User Management CRUD, and CSV/PDF Analytics Report Export endpoints are not implemented.
- **Original Coursework Brief**: See [approjectoption-1-classroomroombookingsystem_14067.pdf](approjectoption-1-classroomroombookingsystem_14067.pdf) for the original CSE201 JavaFX problem statement.
