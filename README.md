# Campus Placement Portal — Simplified Edition

A production-quality full-stack Campus Placement Portal featuring only **two roles** — **Student** and **Placement Officer (Admin)**. Admin creates and manages job postings on behalf of companies.

- **Backend (primary):** Java 17, Spring Boot 3, Spring Security (JWT), Spring Data JPA, Hibernate, MySQL, Maven, Bean Validation, Lombok.
- **Frontend:** React 19, React Router, Axios, Lucide icons. Corporate blue theme with dark-mode toggle.
- **Alternate backend (for the preview environment only):** FastAPI + MongoDB shim mirroring the same REST contract — see `Preview Mode`.

---

## 1. Feature Set (MVP scope)

- Auth: register, login, logout, change-password, reset-password (simulated), JWT sessions, BCrypt hashing, role-based access control.
- Landing page (hero, stats, features).
- Student
  - Profile (skills, branch, department, CGPA, mobile, about, resume PDF upload).
  - Profile-completion meter + progress bar.
  - Job search & filter (title/company/skill, job type).
  - Skill match % against every job.
  - Eligibility gating (CGPA, branch, year, deadline, status).
  - Apply, withdraw, view application history & status.
- Admin
  - Dashboard KPIs.
  - Jobs CRUD (create/update/delete/close, search & filter).
  - Students list, deactivate/activate, delete.
  - Update application status (Applied → Under Review → Shortlisted → Selected / Rejected).
- Global: 404 page, consistent error JSON, input validation, CORS.

Deferred (not in this MVP by user request): interviews, notifications, PDF/Excel reports, analytics charts, chat, coding tests, QR attendance, resume parser, placement drives, email integration.

---

## 2. Repository Layout

```
/app
├── backend-java/                # ✅ Primary deliverable — Spring Boot + MySQL
│   ├── pom.xml
│   ├── docs/
│   │   ├── API_DOCUMENTATION.md
│   │   ├── DATABASE_SCHEMA.md
│   │   ├── ER_DIAGRAM.md
│   │   ├── INSTALLATION_GUIDE.md
│   │   └── USER_MANUAL.md
│   └── src/main/
│       ├── java/com/campusplacement/portal/
│       │   ├── CampusPlacementPortalApplication.java
│       │   ├── config/         (SecurityConfig, WebConfig, AdminSeeder)
│       │   ├── controller/     (Auth, Student, Admin, Health)
│       │   ├── dto/
│       │   ├── entity/         (User, Student, Job, Application, enums)
│       │   ├── exception/      (ApiException, GlobalExceptionHandler)
│       │   ├── repository/
│       │   ├── security/       (JwtService, JwtAuthenticationFilter, UserDetailsServiceImpl)
│       │   ├── service/
│       │   └── util/
│       └── resources/
│           ├── application.properties
│           ├── schema.sql
│           └── data.sql
├── frontend/                    # ✅ React 19 SPA (works with either backend)
│   ├── package.json
│   └── src/
│       ├── App.js, App.css, index.css
│       ├── lib/  (api.js, auth.jsx, Nav.jsx)
│       └── pages/ (Public.jsx, Student.jsx, Admin.jsx)
└── backend/                     # 🟡 FastAPI shim (preview only — mirrors Java API)
    └── server.py
```

---

## 3. Running the Java Backend

Requirements:
- **Java 17+**, **Maven 3.9+**, **MySQL 8+**.

Steps:
```bash
# 1. Create DB (or let the app auto-create):
mysql -uroot -p -e "CREATE DATABASE IF NOT EXISTS campus_placement;"

# 2. Configure credentials in src/main/resources/application.properties
#    (defaults: root/root, jdbc:mysql://localhost:3306/campus_placement)

# 3. Run:
cd backend-java
./mvnw spring-boot:run     # or: mvn spring-boot:run
```

On first boot an admin is seeded automatically:

```
Email:    admin@campus.edu
Password: Admin@123
```

The API is served at `http://localhost:8080/api/*`, uploads under `http://localhost:8080/uploads/*`.

---

## 4. Running the Frontend

```bash
cd frontend
# Point the SPA at your Java backend:
echo "REACT_APP_BACKEND_URL=http://localhost:8080" > .env

yarn install     # or npm install
yarn start       # or npm start
```

Open `http://localhost:3000`.

---

## 5. Preview Mode (this environment)

The Emergent preview container cannot run Java/MySQL. To let you demo the app instantly, a **functionally identical FastAPI + MongoDB backend** is provided in `/app/backend/server.py`, exposing the exact same REST contract used by the React frontend. That is what the preview URL runs.

To use the Java backend instead of the FastAPI shim (on your machine), simply change `REACT_APP_BACKEND_URL` in `frontend/.env` to point at your Spring Boot instance.

---

## 6. Documentation Index

- [`docs/API_DOCUMENTATION.md`](./backend-java/docs/API_DOCUMENTATION.md) — every endpoint, sample request/response.
- [`docs/DATABASE_SCHEMA.md`](./backend-java/docs/DATABASE_SCHEMA.md) — tables, columns, keys.
- [`docs/ER_DIAGRAM.md`](./backend-java/docs/ER_DIAGRAM.md) — ASCII entity-relationship diagram.
- [`docs/INSTALLATION_GUIDE.md`](./backend-java/docs/INSTALLATION_GUIDE.md) — step-by-step setup.
- [`docs/USER_MANUAL.md`](./backend-java/docs/USER_MANUAL.md) — walkthrough for students & admins.

---

## 7. Test Credentials (dev/demo)

| Role    | Email              | Password  |
|---------|--------------------|-----------|
| Admin   | admin@campus.edu   | Admin@123 |
| Student | *self-register*    | *your choice* |

---

## 8. License

MIT — for educational / portfolio use.
