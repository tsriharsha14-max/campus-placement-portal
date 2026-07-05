"""Backend API tests for Campus Placement Portal (FastAPI shim)."""
import os
import uuid
import pytest
import requests

BASE = os.environ.get("REACT_APP_BACKEND_URL", "https://recruit-connect-76.preview.emergentagent.com").rstrip("/")
API = f"{BASE}/api"

ADMIN_EMAIL = "admin@campus.edu"
ADMIN_PASSWORD = "Admin@123"

# unique per-run identifiers
RUN = uuid.uuid4().hex[:8]
STUDENT_EMAIL = f"test_{RUN}@campus.edu"
STUDENT_PASSWORD = "Student@123"
ROLL = f"TEST{RUN.upper()}"


@pytest.fixture(scope="session")
def session():
    return requests.Session()


@pytest.fixture(scope="session")
def admin_token(session):
    r = session.post(f"{API}/auth/login", json={"email": ADMIN_EMAIL, "password": ADMIN_PASSWORD})
    assert r.status_code == 200, r.text
    data = r.json()
    assert data["role"] == "ADMIN"
    return data["token"]


@pytest.fixture(scope="session")
def student_info(session):
    payload = {
        "fullName": "Test Student",
        "email": STUDENT_EMAIL,
        "password": STUDENT_PASSWORD,
        "rollNumber": ROLL,
        "mobile": "9999999999",
        "branch": "CSE",
        "department": "Computer Science",
        "year": 2026,
        "cgpa": 8.5,
    }
    r = session.post(f"{API}/auth/register", json=payload)
    assert r.status_code == 200, r.text
    data = r.json()
    assert data["role"] == "STUDENT"
    assert "token" in data
    return data


@pytest.fixture(scope="session")
def student_token(student_info):
    return student_info["token"]


# ---------- Health ----------
def test_health(session):
    r = session.get(f"{API}/health")
    assert r.status_code == 200
    body = r.json()
    assert body["ok"] is True


# ---------- Auth ----------
def test_login_wrong_password(session):
    r = session.post(f"{API}/auth/login", json={"email": ADMIN_EMAIL, "password": "wrongpw"})
    assert r.status_code == 401
    body = r.json()
    assert "message" in body


def test_admin_login(admin_token):
    assert isinstance(admin_token, str) and len(admin_token) > 20


def test_student_register(student_info):
    assert student_info["email"] == STUDENT_EMAIL


def test_duplicate_email_registration(session, student_info):
    payload = {
        "fullName": "Dup",
        "email": STUDENT_EMAIL,
        "password": "Password@1",
        "rollNumber": f"{ROLL}X",
    }
    r = session.post(f"{API}/auth/register", json=payload)
    assert r.status_code == 409


def test_student_login(session, student_info):
    r = session.post(f"{API}/auth/login", json={"email": STUDENT_EMAIL, "password": STUDENT_PASSWORD})
    assert r.status_code == 200
    assert r.json()["role"] == "STUDENT"


# ---------- Student endpoints ----------
def test_student_jobs_requires_auth(session):
    r = session.get(f"{API}/student/jobs")
    assert r.status_code == 401


def test_student_jobs_list(session, student_token):
    r = session.get(f"{API}/student/jobs", headers={"Authorization": f"Bearer {student_token}"})
    assert r.status_code == 200
    body = r.json()
    assert "items" in body
    assert isinstance(body["items"], list)
    if body["items"]:
        j = body["items"][0]
        assert "skillMatch" in j
        assert "eligible" in j
        assert "ineligibleReason" in j


def test_student_profile_update(session, student_token):
    h = {"Authorization": f"Bearer {student_token}"}
    r = session.put(f"{API}/student/me", json={"skills": "Java, Spring Boot, MySQL, Git", "cgpa": 8.7}, headers=h)
    assert r.status_code == 200
    assert r.json()["cgpa"] == 8.7
    # GET verify
    r2 = session.get(f"{API}/student/me", headers=h)
    assert r2.status_code == 200
    assert r2.json()["skills"] == "Java, Spring Boot, MySQL, Git"


def test_student_dashboard(session, student_token):
    r = session.get(f"{API}/student/dashboard", headers={"Authorization": f"Bearer {student_token}"})
    assert r.status_code == 200
    b = r.json()
    for k in ("applied", "shortlisted", "selected", "eligibleJobs", "completion", "recentApplications"):
        assert k in b


# ---------- Apply flow ----------
@pytest.fixture(scope="session")
def eligible_job_id(session, student_token):
    r = session.get(f"{API}/student/jobs", headers={"Authorization": f"Bearer {student_token}"})
    items = r.json()["items"]
    eligible = [j for j in items if j.get("eligible")]
    if not eligible:
        pytest.skip("No eligible job for test student")
    return eligible[0]["id"]


def test_apply_and_duplicate_and_withdraw(session, student_token, eligible_job_id):
    h = {"Authorization": f"Bearer {student_token}"}
    r = session.post(f"{API}/student/jobs/{eligible_job_id}/apply", headers=h)
    assert r.status_code == 200, r.text
    app_id = r.json()["id"]
    assert r.json()["status"] == "APPLIED"

    # duplicate
    r2 = session.post(f"{API}/student/jobs/{eligible_job_id}/apply", headers=h)
    assert r2.status_code == 409

    # list applications
    r3 = session.get(f"{API}/student/applications", headers=h)
    assert r3.status_code == 200
    assert any(a["id"] == app_id for a in r3.json())

    # withdraw
    r4 = session.delete(f"{API}/student/applications/{app_id}", headers=h)
    assert r4.status_code == 200

    # verify status WITHDRAWN
    r5 = session.get(f"{API}/student/applications", headers=h)
    a = next(a for a in r5.json() if a["id"] == app_id)
    assert a["status"] == "WITHDRAWN"


# ---------- Admin flow ----------
def test_admin_dashboard(session, admin_token):
    r = session.get(f"{API}/admin/dashboard", headers={"Authorization": f"Bearer {admin_token}"})
    assert r.status_code == 200
    for k in ("totalStudents", "totalJobs", "openJobs", "closedJobs",
              "totalApplications", "selectedCount", "shortlistedCount", "rejectedCount"):
        assert k in r.json()


def test_admin_job_crud(session, admin_token):
    h = {"Authorization": f"Bearer {admin_token}"}
    payload = {
        "title": f"TEST_Job_{RUN}",
        "companyName": "TestCo",
        "location": "Remote",
        "jobType": "Full-time",
        "packageOffered": "10 LPA",
        "minCgpa": 6.0,
        "eligibleBranches": "CSE,IT",
        "eligibleYear": 2026,
        "requiredSkills": "Python,SQL",
        "vacancies": 2,
        "deadline": "2028-01-01",
        "status": "OPEN",
    }
    r = session.post(f"{API}/admin/jobs", json=payload, headers=h)
    assert r.status_code == 200
    jid = r.json()["id"]

    # list
    r2 = session.get(f"{API}/admin/jobs", headers=h)
    assert r2.status_code == 200
    assert any(j["id"] == jid for j in r2.json()["items"])

    # update
    payload["title"] = f"TEST_Job_upd_{RUN}"
    r3 = session.put(f"{API}/admin/jobs/{jid}", json=payload, headers=h)
    assert r3.status_code == 200
    assert r3.json()["title"] == payload["title"]

    # close
    r4 = session.post(f"{API}/admin/jobs/{jid}/close", headers=h)
    assert r4.status_code == 200
    assert r4.json()["status"] == "CLOSED"

    # delete
    r5 = session.delete(f"{API}/admin/jobs/{jid}", headers=h)
    assert r5.status_code == 200

    # verify gone
    r6 = session.put(f"{API}/admin/jobs/{jid}", json=payload, headers=h)
    assert r6.status_code == 404


def test_admin_students_list(session, admin_token):
    r = session.get(f"{API}/admin/students", headers={"Authorization": f"Bearer {admin_token}"})
    assert r.status_code == 200
    assert "items" in r.json()


# ---------- Role isolation ----------
def test_student_cannot_access_admin(session, student_token):
    r = session.get(f"{API}/admin/dashboard", headers={"Authorization": f"Bearer {student_token}"})
    assert r.status_code == 403


def test_admin_cannot_access_student(session, admin_token):
    r = session.get(f"{API}/student/me", headers={"Authorization": f"Bearer {admin_token}"})
    assert r.status_code == 403
