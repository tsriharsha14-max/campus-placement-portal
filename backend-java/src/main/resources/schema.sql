-- ===================================================================
-- Campus Placement Portal — MySQL Schema (reference, DDL generated
-- automatically by Hibernate when spring.jpa.hibernate.ddl-auto=update
-- but this file is provided for review, ER-diagram tooling, and
-- fresh installs).
-- ===================================================================

CREATE DATABASE IF NOT EXISTS campus_placement CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE campus_placement;

-- Users (authentication)
CREATE TABLE IF NOT EXISTS users (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name      VARCHAR(120) NOT NULL,
    email          VARCHAR(150) NOT NULL UNIQUE,
    password_hash  VARCHAR(200) NOT NULL,
    role           VARCHAR(20)  NOT NULL,     -- STUDENT | ADMIN
    active         BIT(1)       NOT NULL DEFAULT b'1',
    created_at     DATETIME     NOT NULL,
    updated_at     DATETIME
);

-- Student profile
CREATE TABLE IF NOT EXISTS students (
    id                    BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id               BIGINT NOT NULL UNIQUE,
    roll_number           VARCHAR(40)  NOT NULL UNIQUE,
    mobile                VARCHAR(20),
    branch                VARCHAR(80),
    department            VARCHAR(80),
    year                  INT,
    cgpa                  DECIMAL(4,2),
    skills                VARCHAR(1000),
    resume_url            VARCHAR(500),
    profile_picture_url   VARCHAR(500),
    about                 VARCHAR(2000),
    created_at            DATETIME NOT NULL,
    updated_at            DATETIME,
    CONSTRAINT fk_students_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- Job postings
CREATE TABLE IF NOT EXISTS jobs (
    id                  BIGINT AUTO_INCREMENT PRIMARY KEY,
    title               VARCHAR(150) NOT NULL,
    company_name        VARCHAR(150) NOT NULL,
    location            VARCHAR(150),
    job_type            VARCHAR(40),
    package_offered     VARCHAR(40),
    min_cgpa            DECIMAL(4,2),
    eligible_branches   VARCHAR(300),
    eligible_year       INT,
    required_skills     VARCHAR(1000),
    description         VARCHAR(4000),
    responsibilities    VARCHAR(2000),
    vacancies           INT,
    deadline            DATE,
    status              VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    created_at          DATETIME NOT NULL,
    updated_at          DATETIME,
    INDEX idx_jobs_status  (status),
    INDEX idx_jobs_company (company_name)
);

-- Applications
CREATE TABLE IF NOT EXISTS applications (
    id                    BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id            BIGINT NOT NULL,
    job_id                BIGINT NOT NULL,
    status                VARCHAR(20) NOT NULL,   -- APPLIED,UNDER_REVIEW,SHORTLISTED,SELECTED,REJECTED,WITHDRAWN
    skill_match_percent   INT,
    note                  VARCHAR(1000),
    applied_at            DATETIME NOT NULL,
    updated_at            DATETIME,
    UNIQUE KEY uq_app_student_job (student_id, job_id),
    INDEX idx_app_status  (status),
    INDEX idx_app_student (student_id),
    CONSTRAINT fk_app_student FOREIGN KEY (student_id) REFERENCES students(id) ON DELETE CASCADE,
    CONSTRAINT fk_app_job     FOREIGN KEY (job_id)     REFERENCES jobs(id)     ON DELETE CASCADE
);
