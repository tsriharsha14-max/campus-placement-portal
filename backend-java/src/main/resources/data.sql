-- Seed data. Runs on first boot when jobs table is empty.
-- Password for admin below is BCrypt hash of "Admin@123".
-- If you prefer the runtime seeder (AdminSeeder.java) leave this file's admin insert; it's idempotent.

INSERT INTO users (id, full_name, email, password_hash, role, active, created_at)
SELECT 1, 'Placement Officer', 'admin@campus.edu',
       '$2a$10$D2Ni6zJ82L1s/Xym1p3D2eO7YyFtR4FyRSaXIeGjTt5MZWmO7XvT.', 'ADMIN', 1, NOW()
WHERE NOT EXISTS (SELECT 1 FROM users WHERE email = 'admin@campus.edu');

-- Sample jobs (only insert if empty)
INSERT INTO jobs (title, company_name, location, job_type, package_offered, min_cgpa,
                  eligible_branches, eligible_year, required_skills, description,
                  responsibilities, vacancies, deadline, status, created_at)
SELECT 'Software Engineer', 'Acme Corp', 'Bengaluru', 'Full-time', '12 LPA', 7.00,
       'CSE,IT,ECE', 2026, 'Java,Spring Boot,MySQL,Git',
       'Backend engineer role focused on Java microservices.',
       'Design APIs, write tests, deploy services.', 5, '2026-06-30', 'OPEN', NOW()
WHERE NOT EXISTS (SELECT 1 FROM jobs LIMIT 1);

INSERT INTO jobs (title, company_name, location, job_type, package_offered, min_cgpa,
                  eligible_branches, eligible_year, required_skills, description,
                  responsibilities, vacancies, deadline, status, created_at)
SELECT 'Frontend Developer', 'Northwind', 'Remote', 'Full-time', '10 LPA', 6.50,
       'CSE,IT', 2026, 'React,JavaScript,CSS,Git',
       'Build delightful user experiences with React.',
       'Ship UI, collaborate with designers.', 3, '2026-07-15', 'OPEN', NOW()
WHERE (SELECT COUNT(*) FROM jobs) < 2;

INSERT INTO jobs (title, company_name, location, job_type, package_offered, min_cgpa,
                  eligible_branches, eligible_year, required_skills, description,
                  responsibilities, vacancies, deadline, status, created_at)
SELECT 'Data Analyst Intern', 'Globex', 'Hyderabad', 'Internship', '40k stipend', 7.50,
       'CSE,IT,ECE,EEE', 2026, 'Python,SQL,Excel',
       'Analyze customer data and build dashboards.',
       'SQL queries, dashboards, insights.', 2, '2026-05-31', 'OPEN', NOW()
WHERE (SELECT COUNT(*) FROM jobs) < 3;
