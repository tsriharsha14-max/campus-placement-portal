# API Documentation — Campus Placement Portal

Base URL (Java): `http://localhost:8080`
Base URL (preview / FastAPI shim): `${REACT_APP_BACKEND_URL}`

All JSON. All non-public endpoints require `Authorization: Bearer <token>`.

Error shape:
```json
{ "timestamp": "2026-01-08T10:00:00", "status": 400, "error": "Bad Request",
  "message": "You are not eligible. Minimum CGPA required: 7.00" }
```

---

## Auth (`/api/auth`)

### POST `/register`  (public)
Register a new **student**. Creates User (role=STUDENT) + Student profile.

Request:
```json
{ "fullName": "Alice K.", "email": "alice@campus.edu", "password": "P@ssword1",
  "rollNumber": "CS22B001", "mobile": "9876543210",
  "branch": "CSE", "department": "Engineering", "year": 2026, "cgpa": 8.4 }
```
Response `200`:
```json
{ "token": "<jwt>", "userId": 12, "fullName": "Alice K.",
  "email": "alice@campus.edu", "role": "STUDENT", "studentId": 7 }
```

### POST `/login` (public)
```json
{ "email": "alice@campus.edu", "password": "P@ssword1" }
```
Same response shape as `/register`.

### POST `/logout`  → `{ "ok": true }`

### POST `/change-password` (auth)
```json
{ "currentPassword": "old", "newPassword": "new123" }
```

### POST `/reset-password`  (public, MVP simulated)
Sets a new password directly by email (no email flow).
```json
{ "email": "alice@campus.edu", "newPassword": "new123" }
```

---

## Student (`/api/student`, role STUDENT)

| Method | Path                              | Purpose |
|--------|-----------------------------------|---------|
| GET    | `/me`                             | Get my profile + `completion` object |
| PUT    | `/me`                             | Update profile fields (partial) |
| POST   | `/me/resume`                      | Upload resume PDF (multipart `file`) |
| POST   | `/me/avatar`                      | Upload profile picture (multipart `file`) |
| GET    | `/dashboard`                      | KPIs: applied, eligibleJobs, shortlisted, selected, completion, recentApplications |
| GET    | `/jobs?q=&location=&jobType=&page=&size=` | Paged OPEN jobs, includes `skillMatch`, `eligible`, `ineligibleReason` |
| GET    | `/jobs/{id}`                      | Single job with eligibility info |
| POST   | `/jobs/{id}/apply`                | Apply. 400 if not eligible / deadline passed. 409 if already applied. |
| GET    | `/applications`                   | List my applications (newest first) |
| DELETE | `/applications/{id}`              | Withdraw an application (not allowed once SELECTED/REJECTED or deadline passed) |

### Sample: GET `/api/student/me`
```json
{
  "id": 7, "fullName": "Alice K.", "email": "alice@campus.edu",
  "rollNumber": "CS22B001", "mobile": "9876543210",
  "branch": "CSE", "department": "Engineering", "year": 2026, "cgpa": 8.4,
  "skills": "Java,Spring Boot,MySQL,Git", "about": "...",
  "resumeUrl": "/uploads/resumes/abc.pdf", "profilePictureUrl": null,
  "completion": { "percent": 83, "checks": { "personal": true, "education": true,
     "skills": true, "resume": true, "profilePicture": false, "about": true } }
}
```

### Sample: GET `/api/student/jobs` item
```json
{ "id": 3, "title": "Software Engineer", "companyName": "Acme Corp",
  "location": "Bengaluru", "jobType": "Full-time", "packageOffered": "12 LPA",
  "minCgpa": 7.0, "eligibleBranches": "CSE,IT,ECE", "eligibleYear": 2026,
  "requiredSkills": "Java,Spring Boot,MySQL,Git",
  "vacancies": 5, "deadline": "2026-06-30", "status": "OPEN",
  "skillMatch": 75, "eligible": true, "ineligibleReason": null }
```

Application status lifecycle:
`APPLIED → UNDER_REVIEW → SHORTLISTED → SELECTED | REJECTED` (or `WITHDRAWN` by student)

---

## Admin (`/api/admin`, role ADMIN)

| Method | Path                                  | Purpose |
|--------|---------------------------------------|---------|
| GET    | `/dashboard`                          | Totals: students, jobs, applications, status counts |
| GET    | `/students?q=&page=&size=`            | Paged students, searchable by name/roll/skill/dept |
| PATCH  | `/students/{id}/active?active=true`   | Activate/deactivate |
| DELETE | `/students/{id}`                      | Delete student (cascade applications) |
| GET    | `/jobs?q=&status=&page=&size=`        | Paged jobs |
| POST   | `/jobs`                               | Create job |
| PUT    | `/jobs/{id}`                          | Update job |
| DELETE | `/jobs/{id}`                          | Delete job (cascade applications) |
| POST   | `/jobs/{id}/close`                    | Mark job CLOSED |
| GET    | `/jobs/{jobId}/applications`          | Paged applications for a job |
| PATCH  | `/applications/{id}/status`           | Update status |

### Sample: POST `/api/admin/jobs`
```json
{ "title": "Backend Engineer", "companyName": "Acme Corp",
  "location": "Bengaluru", "jobType": "Full-time", "packageOffered": "14 LPA",
  "minCgpa": 7.0, "eligibleBranches": "CSE,IT", "eligibleYear": 2026,
  "requiredSkills": "Java,Spring Boot,MySQL", "vacancies": 3,
  "deadline": "2026-08-30", "status": "OPEN",
  "description": "...", "responsibilities": "..." }
```

### Sample: PATCH `/api/admin/applications/{id}/status`
```json
{ "status": "SHORTLISTED", "note": "Great fit — call for round 1" }
```

Valid status values:
`APPLIED, UNDER_REVIEW, SHORTLISTED, SELECTED, REJECTED, WITHDRAWN`.

---

## Files

Uploaded PDFs / images live under `/uploads/<subdir>/<uuid>.<ext>` and are served publicly by the backend for convenience. Swap for S3/GCS in production.

---

## HTTP Status Codes

- `200 OK`
- `400 Bad Request` — validation, business rules (not eligible, wrong password)
- `401 Unauthorized` — missing/invalid token
- `403 Forbidden` — wrong role / inactive account
- `404 Not Found`
- `409 Conflict` — duplicate email / roll / already applied
- `415 Unsupported Media Type` — non-PDF resume, wrong image type
- `500 Internal Server Error`
