# JobQuench: Campus Placement Management System

Java 21 / Spring Boot 3 backend, React + Vite frontend, MySQL 8 database. Based on the paper "JobQuench" (Rajalakshmi Engineering College). Five roles, each with its own dashboard: **Student, Recruiter, Placement Officer, Admin, Alumni**.

> **Honest status.** This code base was written without network access in the authoring environment, so it has **never been compiled or run**: no `mvn`, no `npm install`, no MySQL. It has only been syntax-checked (Java parse, esbuild for JSX) and cross-read against the backend contracts. Expect to fix a few compile or runtime errors on first build. Section 9 lists what to check first.

## 1. Repository layout

```
JobQuench/
  backend/    Spring Boot application (Maven)   -> src/main, src/test
  frontend/   React + Vite SPA                  -> src, Vitest tests
  database/   schema.sql, sample_data.sql
  uploads/    only used by older versions; files are now kept outside the project (see section 4); git-ignored
  docs/       API.md, JobQuench.postman_collection.json
  scripts/    smoke-test.mjs (end-to-end check against a running backend)
  docker-compose.yml   optional MySQL container
```

## 2. Prerequisites

| Tool | Version | Notes |
|---|---|---|
| JDK | 21 | |
| Maven | 3.9+ | |
| Node.js | 18+ (20 recommended) | |
| MySQL | 8.0 | or `docker compose up -d` |
| `mysqldump` / `mysql` CLIs | any 8.x | only for the Admin > Backups page |

## 3. Database

Option A, Docker:
```bash
export DB_PASSWORD='choose-a-password'
docker compose up -d
```
Option B, local MySQL: nothing to create by hand; the JDBC URL has `createDatabaseIfNotExist=true`.

Schema and demo data (optional but recommended for a first run):
```bash
mysql -u root -p < database/schema.sql          # creates jobquench_app and 47 tables
mysql -u root -p < database/sample_data.sql     # demo users, companies, jobs, drives ...
```
`schema.sql` was generated from the JPA entities. If you skip it, Hibernate creates the tables itself (`DDL_AUTO=update`, the default). On startup the application also seeds roles, departments, an academic year and a skill catalogue, and creates the admin account from `ADMIN_EMAIL` / `ADMIN_PASSWORD`.

## 4. Configuration (environment variables)

Nothing secret is stored in the repository. Every value has a development default in `application.properties`; **change the secrets for any shared deployment**.

| Variable | Default | Purpose |
|---|---|---|
| `DB_HOST`, `DB_PORT` | `localhost`, `3306` | MySQL location |
| `DB_USERNAME`, `DB_PASSWORD` | `root`, empty | MySQL credentials |
| `JWT_SECRET` | dev placeholder | **Set a long random value** (>= 32 chars) |
| `JWT_EXPIRATION_MS` | `86400000` | Token lifetime (24 h) |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | `admin@jobquench.com`, `Admin@12345` | Bootstrap admin; change in production |
| `CORS_ORIGINS`, `FRONTEND_URL` | `http://localhost:5173,...` | Allowed origins, link base in e-mails |
| `UPLOAD_DIR` | `<home folder>/jobquench-data/uploads` | Resumes, documents, logos, profile pictures. Use an absolute path (see below) |
| `UPLOAD_LEGACY_DIRS` | empty | Older `uploads` folders to copy missing files from, separated by `;` (see below) |
| `BACKUP_DIR`, `MYSQLDUMP_PATH`, `MYSQL_PATH` | `<UPLOAD_DIR>/backups`, `mysqldump`, `mysql` | Backups |
| `MAIL_ENABLED`, `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_FROM` | disabled | SMTP. Without it, notifications are in-app only |
| `REQUIRE_EMAIL_VERIFICATION` | `false` | Require activation e-mail before first login (needs SMTP) |
| `DDL_AUTO` | `update` | Use `validate` once `schema.sql` is loaded |
| `GEMINI_API_KEY` | empty (AI off) | Enables the AI assistant and AI resume feedback (see section 8a) |
| `AI_MODEL`, `AI_BASE_URL`, `AI_MAX_TOKENS`, `AI_REQUESTS_PER_HOUR` | `gemini-3.5-flash-lite`, Gemini URL, `1024`, `30` | AI tuning and per-user hourly limit |
| `DB_NAME` | `jobquench_app` | Database name |

### Where uploaded files are kept (and the "file not found" after a restart)

Resumes, documents, logos and profile pictures are saved on disk, and the database stores only each file's name relative to the upload folder. The upload folder is therefore part of your data, like the database, and must be the same folder on every run.

- **Default:** `<your home folder>/jobquench-data/uploads`, for example `C:\Users\Anwar\jobquench-data\uploads` on Windows. It is outside the project, so restarting the server from another folder, starting it from an IDE instead of the terminal, or unzipping a newer copy of the project does not lose files. The folder in use is printed in the console at startup (`Uploaded files are stored in ...`).
- **Why this changed:** earlier versions used `../uploads`, which Java resolves against the folder the server was *started from*. Start it from somewhere else and the database still listed the resumes while the server looked in an empty folder, which showed as "File not found".
- **Older files are found automatically** in the usual old places (the `uploads` folder next to the project, and the ones next to where the server was started). A file found there is copied into the new folder the first time it is opened, and the old folder is left untouched.
- **Old files somewhere else**, for example a previous unzipped copy of the project: point `UPLOAD_LEGACY_DIRS` at that copy's `uploads` folder (separate several with `;`) and restart, or copy its contents into the new folder.

  ```powershell
  $env:UPLOAD_LEGACY_DIRS = "D:\path\to\old-copy\uploads"
  mvn spring-boot:run
  ```
- **Startup check:** the console reports how many resume and document files listed in the database cannot be found on disk. A resume whose file is missing shows a "File missing" badge, and opening it explains that the student needs to upload it again.
- **Back up this folder together with the database.** Restoring a database backup on another machine without the matching upload folder gives the same missing-file state.

## 5. Run

Backend:
```bash
cd backend
export DB_PASSWORD='...' JWT_SECRET='...'
mvn spring-boot:run          # http://localhost:8080 , Swagger UI at /swagger-ui.html
```
Frontend:
```bash
cd frontend
npm install
npm run dev                  # http://localhost:5173 (proxies /api and /ws to :8080)
```
Production build: `npm run build`, then serve `frontend/dist` and set `VITE_API_URL` / `VITE_WS_URL` (see `frontend/.env.example`).

## 6. Demo accounts (only after `sample_data.sql`)

| Role | E-mail | Password |
|---|---|---|
| Admin | admin@jobquench.com | `Admin@12345` |
| Placement officer | officer@jobquench.com | `Password@123` |
| Recruiter | recruiter@technova.example.com, recruiter@cloudwave.example.com | `Password@123` |
| Student | student1@jobquench.com ... student4@jobquench.com | `Password@123` |
| Alumni | alumni@jobquench.com | `Password@123` |

Delete these accounts before real use.

## 7. Tests

```bash
cd backend && mvn test        # JUnit 5 + Mockito + MockMvc on in-memory H2 (no MySQL needed)
cd frontend && npm test       # Vitest + Testing Library
node scripts/smoke-test.mjs   # against a running backend with sample data
```
Backend tests cover authentication, role-based authorization, the full application workflow (apply, shortlist, interview, select, offer, accept, placement), eligibility rules and report export. Frontend tests cover the formatting utilities, the workflow transition table, `DataTable`, `Pagination` and `ProtectedRoute`.

## 8. Features by role

- **Student:** profile with completion score, resumes, document upload; job search with eligibility and rule-based match percentage; apply / withdraw; drives; interviews; offers (accept / decline); courses and progress; alumni directory, mentorship requests, chat; company reviews; surveys and feedback; notifications.
- **Recruiter:** company profile and logo; create / edit jobs and submit for approval; applicant lists with filters; shortlist, schedule interviews (overlap detection), record results, make offers; analytics.
- **Placement officer:** student eligibility; company verification; job approval queue; drives with registrations and attendance; all applications; placement records; document verification; surveys; reports with CSV / Excel / PDF export; alumni and course management; review moderation.
- **Admin:** user CRUD, status, roles, password reset; departments; academic years; system settings (matching weights, reminders, announcement); audit logs; database backups and restore.
- **Alumni:** profile, opportunities, mentorship requests, chat.

Application workflow (the server is authoritative): Applied -> Under review -> Shortlisted -> Interview scheduled -> Selected -> Offered -> Accepted / Declined; Rejected from any pre-offer stage; Withdrawn by the student.

## 8a. New in version 2

- **Profile pictures:** every role can upload a PNG or JPG (max 5 MB) from the account menu (top right, *My account*). It shows in the header; other users' pictures are served only to signed-in users.
- **Resume analyzer** (Student > *Resume Analyzer*): reads the text of an uploaded PDF and scores it out of 100 with fixed rules (contact details, standard sections, length, action verbs, measurable results, skills from the skill catalogue, bullet structure), lists concrete fixes, and can compare against an open job's required skills. This scoring is rule-based, **not machine learning**. Scanned (image-only) PDFs cannot be read. Optional *AI feedback* adds written advice (needs the AI key; the resume text is sent to the AI provider with e-mail and phone removed, only when the student ticks the box).
- **AI assistant:** a chat bubble (bottom right) for every role with role-specific help (interview preparation for students, job descriptions for recruiters, announcements for officers). The backend calls the Google Gemini API with `GEMINI_API_KEY`; without the key the bubble says the assistant is off. It can give advice and draft text but cannot see other users' data or act in the system. Student questions include a short profile summary (department, CGPA, skills; never name, e-mail or phone). Usage is limited per user per hour, and it costs API credits. Answers can be wrong.
- **E-mail notifications for students, recruiters, officers and admins:** every in-app notification (application and interview updates, job and company approvals, new applicants, drives, documents, announcements) is also sent as an HTML e-mail when SMTP is configured. Each user can switch e-mail off in *My account*; chat messages are never e-mailed. Placement officers can send announcements to a role from *Notifications*; the admin can send a test e-mail from *Settings*.
- **Upgrading an existing database:** run `database/upgrade_v2.sql` (two new `users` columns), or let Hibernate add them with `DDL_AUTO=update`.

## 8b. New in version 3: interface redesign

The whole front end was redesigned as one design system, called *Quench*. An application cools from a hot, unresolved submission to a settled offer, and one colour scale (ember, amber, rose, violet, steel, teal) carries that idea through the progress tracks, the landing-page curve, the history timeline and the active menu item.

- **Light and dark themes:** the toggle is in the top bar and in the command palette. The choice is remembered in the browser and follows the system setting until you pick one.
- **App shell:** a navigation rail with grouped links and unread counts for each role, a command palette (Ctrl+K, or Cmd+K on a Mac) to jump to any page or run an action, a notification panel that updates live, and a drawer on phones.
- **Screens:** new landing page, sign-in, registration and password screens; dashboards for every role; job search; job details with an eligibility checklist; application tracking with a stage track and history; notifications.
- **Charts:** a colour-blind-checked palette in both themes, a Chart / Table switch on every chart, and status shown with an icon or dot and a label, never by colour alone.
- **Where to change the look:** `frontend/src/styles/tokens.css` holds the colours, type and both themes. `bootstrap-theme.css` maps them onto Bootstrap, and `components.css`, `shell.css` and `public.css` hold the rest. No npm packages were added.
- **Fonts:** Archivo (headings) and Geist (interface) are loaded from Google Fonts in `frontend/index.html`. Without internet access the app falls back to system fonts.

## 9. Known limitations and things to verify

- **Never compiled or executed** (see top). First build may surface typos or API mismatches; the sections most worth a careful first test are WebSocket/STOMP chat, report export (POI / OpenPDF), backups, and the Specification-based filters.
- **Matching is rule-based**, a weighted score of skills, CGPA, department, graduation year and academic criteria (weights editable in Admin > Settings). It is **not machine learning**.
- The JWT blacklist is **in memory**: logged-out tokens become valid again after a backend restart until they expire, and it does not work across multiple instances.
- Backups call `mysqldump` / `mysql` through the shell; they must be installed on the backend host. Restore overwrites current data.
- E-mail needs real SMTP credentials; otherwise only in-app notifications are produced.
- Editing a published job returns it to the approval queue. `WITHDRAWN` was added to the application states beyond the paper. Admin "delete user" deactivates the account (history is kept).
- `schema.sql` and `sample_data.sql` were not executed against a real MySQL server.
- File uploads are limited to 5 MB and validated by extension and size; there is no antivirus scanning. Files live on the server's disk, not in the database (see section 4).
- AI features need internet access from the backend server and a paid API key; they are off by default.
- The redesigned screens were rendered in headless Chromium against a mocked API and checked for layout errors, but the interface has not been run against the real backend, and there are no end-to-end browser tests. The two web fonts were not available in that check, so the final typography should be reviewed once in a normal browser.

## 10. API

See `docs/API.md` (all endpoints, generated from the controllers) and import `docs/JobQuench.postman_collection.json` into Postman. Run *Auth > POST /api/auth/login* first; the token is saved automatically. Request bodies in the collection are skeletons built from DTO field names: replace the placeholder values.

## 10. New in this version

- **Sign in with Google.** Create an OAuth 2.0 *Web application* client at console.cloud.google.com (APIs and Services, Credentials), add `http://localhost:5173` as an authorised JavaScript origin, then start the server with `GOOGLE_CLIENT_ID=<your client id>`. Without it the button is hidden. The server verifies the Google token and signs in the account that has the same verified e-mail; someone with no account is sent to the registration form with name and e-mail filled in (a student still needs a registration number, department and graduation year).
- **Placement analytics** (placement officer and admin): `Placement analytics` in the menu, backed by `GET /api/insights/analytics`.
- **Skill gap** (student): `Skill gap` in the menu, backed by `GET /api/insights/skill-gap`. It lists skills asked for by open jobs that are missing from the profile.
- **Add to calendar** (student): the Interview schedule page downloads an `.ics` file (`GET /api/interviews/my.ics`).
- **Docker.** `docker compose -f docker-compose.full.yml up --build` starts MySQL, the back end and the front end (needs `DB_PASSWORD`, `JWT_SECRET`, `ADMIN_PASSWORD`). The site is then at http://localhost:8081.
- **CI.** `.github/workflows/ci.yml` runs `mvn test`, `npm test` and `npm run build` on every push.
