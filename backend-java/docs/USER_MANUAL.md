# User Manual

## For Students

1. **Register**: Click **Register** on the landing page. Provide full name, roll number, email, password, branch, department, graduation year and CGPA.
2. **Sign in**: You’ll be redirected to your **Dashboard** showing profile completion, application counters, and recent applications.
3. **Complete your profile**: Go to **Profile** and fill skills (comma-separated: e.g. `Java, Spring Boot, MySQL`), about section, and upload your **Resume PDF**. Your **Profile Completion %** on the dashboard updates automatically.
4. **Browse Jobs**: Search by keyword, filter by job type. Each job card shows:
    - **Skill Match %** (based on your current skills)
    - Eligibility chip — **Eligible** or **Not eligible** with reason (CGPA / branch / year / deadline)
5. **Apply**: Click **Apply** on any eligible job. Duplicate applications and deadline-passed jobs are blocked.
6. **Track**: **My Applications** shows job, applied date, current match %, and status. You can **Withdraw** while status is `APPLIED`, `UNDER_REVIEW`, or `SHORTLISTED`.

Status lifecycle:
`APPLIED → UNDER_REVIEW → SHORTLISTED → SELECTED / REJECTED`.

## For Placement Officer (Admin)

Sign in with the seeded credentials (`admin@campus.edu` / `Admin@123`).

- **Dashboard** — real-time KPIs (students, open jobs, applications, selections).
- **Manage Jobs** — Create/Edit/Delete/Close. Enter title, company, package, min CGPA, eligible branches (CSV), year, required skills (CSV), vacancies, deadline (YYYY-MM-DD), description, responsibilities.
- **Manage Students** — Search by name/roll/skill/department; deactivate accounts; delete records.
- **Update Application Status** — (via API) `PATCH /api/admin/applications/{id}/status` with body `{"status":"SHORTLISTED", "note":"..."}`.

## Theme

Toggle the moon/sun icon in the top bar for dark mode. Your preference is remembered on this device.
