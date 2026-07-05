# ER Diagram

```
                ┌───────────────────────┐
                │        users          │
                │───────────────────────│
                │ id           PK       │
                │ full_name             │
                │ email  UQ             │
                │ password_hash         │
                │ role  (STUDENT|ADMIN) │
                │ active                │
                └───────────┬───────────┘
                            │ 1
                            │
                            │ 1
                ┌───────────▼───────────┐
                │      students         │
                │───────────────────────│
                │ id             PK     │
                │ user_id   UQ   FK ────┘
                │ roll_number   UQ      │
                │ branch / department   │
                │ year / cgpa           │
                │ skills / resume_url   │
                └───────────┬───────────┘
                            │ 1
                            │
                            │ *
                ┌───────────▼───────────┐          *          ┌────────────┐
                │    applications       │─────────────────────►│    jobs    │
                │───────────────────────│         1            │────────────│
                │ id                PK  │                      │ id     PK  │
                │ student_id  FK        │                      │ title      │
                │ job_id      FK        │                      │ company    │
                │ status                │                      │ min_cgpa   │
                │ skill_match_percent   │                      │ status     │
                │ note / applied_at     │                      │ deadline   │
                │ UNIQUE(student, job)  │                      └────────────┘
                └───────────────────────┘
```

Cardinalities:
- `users 1 — 1 students`  (only role=STUDENT has a students row; ADMIN has none)
- `students 1 — * applications * — 1 jobs`
- `applications` enforces `UNIQUE(student_id, job_id)`.
