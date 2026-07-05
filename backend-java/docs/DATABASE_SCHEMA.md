# Database Schema

Database name: `campus_placement`   (auto-created via JDBC URL flag)

## Tables

### `users`
| Column        | Type          | Notes                                  |
|---------------|---------------|----------------------------------------|
| id            | BIGINT PK     | AUTO_INCREMENT                         |
| full_name     | VARCHAR(120)  | NOT NULL                               |
| email         | VARCHAR(150)  | UNIQUE, NOT NULL                       |
| password_hash | VARCHAR(200)  | BCrypt (`$2a$…`)                       |
| role          | VARCHAR(20)   | `STUDENT` \| `ADMIN`                   |
| active        | BIT(1)        | Default `1`                            |
| created_at    | DATETIME      | NOT NULL                               |
| updated_at    | DATETIME      |                                        |

### `students` (1-1 with `users`)
| Column               | Type          | Notes                     |
|----------------------|---------------|---------------------------|
| id                   | BIGINT PK     |                           |
| user_id              | BIGINT UNIQUE | FK → users.id (CASCADE)   |
| roll_number          | VARCHAR(40) UNIQUE | NOT NULL             |
| mobile               | VARCHAR(20)   |                           |
| branch               | VARCHAR(80)   |                           |
| department           | VARCHAR(80)   |                           |
| year                 | INT           | Graduation year           |
| cgpa                 | DECIMAL(4,2)  | 0.00 – 10.00              |
| skills               | VARCHAR(1000) | CSV                       |
| resume_url           | VARCHAR(500)  |                           |
| profile_picture_url  | VARCHAR(500)  |                           |
| about                | VARCHAR(2000) |                           |
| created_at           | DATETIME NN   |                           |
| updated_at           | DATETIME      |                           |

### `jobs`
| Column             | Type          | Notes                       |
|--------------------|---------------|-----------------------------|
| id                 | BIGINT PK     |                             |
| title              | VARCHAR(150)  | NOT NULL                    |
| company_name       | VARCHAR(150)  | NOT NULL, indexed           |
| location           | VARCHAR(150)  |                             |
| job_type           | VARCHAR(40)   | Full-time / Internship / …  |
| package_offered    | VARCHAR(40)   |                             |
| min_cgpa           | DECIMAL(4,2)  |                             |
| eligible_branches  | VARCHAR(300)  | CSV                         |
| eligible_year      | INT           |                             |
| required_skills    | VARCHAR(1000) | CSV                         |
| description        | VARCHAR(4000) |                             |
| responsibilities   | VARCHAR(2000) |                             |
| vacancies          | INT           |                             |
| deadline           | DATE          |                             |
| status             | VARCHAR(20)   | `OPEN` \| `CLOSED`, indexed |
| created_at         | DATETIME NN   |                             |
| updated_at         | DATETIME      |                             |

### `applications`
| Column               | Type          | Notes                          |
|----------------------|---------------|--------------------------------|
| id                   | BIGINT PK     |                                |
| student_id           | BIGINT        | FK → students.id (CASCADE)     |
| job_id               | BIGINT        | FK → jobs.id (CASCADE)         |
| status               | VARCHAR(20)   | see lifecycle below, indexed   |
| skill_match_percent  | INT           | cached at apply-time (0–100)   |
| note                 | VARCHAR(1000) | admin note                     |
| applied_at           | DATETIME NN   |                                |
| updated_at           | DATETIME      |                                |
| UNIQUE(student_id, job_id) — a student can only apply once per job |

## Application status lifecycle
```
APPLIED → UNDER_REVIEW → SHORTLISTED → SELECTED
                                    ↘ REJECTED
Student can withdraw (→ WITHDRAWN) before SELECTED/REJECTED and before deadline.
```

## Indexes
- `users.email` (unique)
- `students.roll_number` (unique), `students.user_id` (unique)
- `jobs.status`, `jobs.company_name`
- `applications.status`, `applications.student_id`, unique(`student_id`,`job_id`)
