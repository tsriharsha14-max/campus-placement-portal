# Campus Placement Portal — PRD

## Original Problem Statement (summary)
Build a production-quality Campus Placement Portal. User requested a **simplified two-role variant**: **Student + Admin only** (no Company). Admin creates and manages jobs on behalf of companies. Exclude interviews, notifications, analytics, chat, coding tests, QR attendance, PDF reports, resume parser, email integration, and placement drives. Tech stack: **Java Spring Boot + MySQL + React frontend**.

## User Personas
1. **Student** — self-registers, builds a profile with skills/CGPA/resume, searches jobs, applies, tracks status.
2. **Placement Officer (Admin)** — signs in with seeded credentials, creates/edits/closes jobs, reviews applications and moves them through the pipeline, manages student accounts.

## Core Requirements (static)
- Auth: register, login, logout, change-password, reset-password (simulated), JWT + BCrypt + RBAC.
- Landing page (hero, stats, features).
- Student: profile (skills, CGPA, resume PDF upload), profile completion %, job listings & search, skill match %, eligibility gating, apply / withdraw, application history & status.
- Admin: dashboard KPIs, jobs CRUD (create/edit/delete/close), students list (activate/deactivate/delete), update application status.
- Clean corporate blue UI, dark mode toggle, responsive layout, sidebar navigation, tables, cards, animations.
- Validation, global error handling, custom 404.

## What's Been Implemented (2026-01-08)
- **Spring Boot backend** (`/app/backend-java/`): full Maven project, JPA entities (User, Student, Job, Application), repositories, DTOs, services, controllers (Auth, Student, Admin), Spring Security 6 with JWT filter (jjwt 0.12), BCrypt, admin seeder, file uploads, global exception handler, schema.sql + data.sql, application.properties for MySQL.
- **FastAPI mirror backend** (`/app/backend/server.py`): mirrors the exact Java REST contract with MongoDB storage so the preview environment can run the app end-to-end. Bearer JWT auth (PyJWT + bcrypt), admin seed, sample jobs.
- **React frontend** (`/app/frontend/`): corporate blue theme + dark-mode toggle, Sora typography, sticky top bar, sidebar layout, landing page, login/register/forgot-password, student dashboard/profile/jobs/applications, admin dashboard/jobs/students, resume upload, 404 route, data-testid attributes throughout.
- **Docs** (`/app/backend-java/docs/` + `/app/README.md`): API documentation, database schema, ER diagram (ASCII), installation guide, user manual.

## Prioritized Backlog (P0/P1/P2)
- **P0** – Deferred by user: interviews, notifications, analytics/charts, PDF/Excel report exports, placement drives, email integration.
- **P1** – Company (recruiter) role reintroduction, admin analytics dashboard (branch-wise placement, avg/highest package), audit logs.
- **P2** – Bookmarks/favorites, recently viewed jobs, job recommendations, chat, coding tests, QR attendance, resume parser, video interviews, offer letter generator.

## Next Tasks
- Optional: Playwright e2e tests via testing agent (frontend only, since Java backend can’t run in preview).
- Optional: Add analytics charts (Recharts) for Admin dashboard as a v2 feature.
- Optional: Wire real email flow (Resend/SendGrid) for the reset-password endpoint.
