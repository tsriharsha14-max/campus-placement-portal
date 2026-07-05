"""
Campus Placement Portal - FastAPI mirror backend.

Purpose:
  The primary deliverable is a Spring Boot + MySQL backend at /app/backend-java/.
  This FastAPI service mirrors the same REST API contract so the React frontend
  is fully functional in the Emergent preview environment. All endpoints, request
  shapes, and response fields intentionally match the Java implementation.

Storage: MongoDB (users, students, jobs, applications).
Auth:    Bearer JWT (email/password).
"""
from dotenv import load_dotenv
from pathlib import Path
ROOT_DIR = Path(__file__).parent
load_dotenv(ROOT_DIR / ".env")

import os
import uuid
import bcrypt
import jwt as pyjwt
from datetime import datetime, timezone, timedelta, date
from typing import Optional, List

from fastapi import FastAPI, APIRouter, Depends, HTTPException, Request, UploadFile, File, Query
from fastapi.responses import JSONResponse
from fastapi.staticfiles import StaticFiles
from starlette.middleware.cors import CORSMiddleware
from pydantic import BaseModel, EmailStr, Field, field_validator
from motor.motor_asyncio import AsyncIOMotorClient

# ---------- Env ----------
MONGO_URL = os.environ["MONGO_URL"]
DB_NAME = os.environ["DB_NAME"]
JWT_SECRET = os.environ["JWT_SECRET"]
JWT_ALG = "HS256"
JWT_EXP_HOURS = 24
ADMIN_EMAIL = os.environ.get("ADMIN_EMAIL", "admin@campus.edu")
ADMIN_PASSWORD = os.environ.get("ADMIN_PASSWORD", "Admin@123")

client = AsyncIOMotorClient(MONGO_URL)
db = client[DB_NAME]

app = FastAPI(title="Campus Placement Portal API")
api = APIRouter(prefix="/api")

# Uploads dir (served under /uploads/)
UPLOAD_DIR = ROOT_DIR / "uploads"
UPLOAD_DIR.mkdir(exist_ok=True)
(UPLOAD_DIR / "resumes").mkdir(exist_ok=True)
(UPLOAD_DIR / "avatars").mkdir(exist_ok=True)
app.mount("/uploads", StaticFiles(directory=str(UPLOAD_DIR)), name="uploads")

# ---------- Helpers ----------
def now_iso() -> str:
    return datetime.now(timezone.utc).isoformat()

def hash_pw(p: str) -> str:
    return bcrypt.hashpw(p.encode(), bcrypt.gensalt()).decode()

def verify_pw(p: str, h: str) -> bool:
    try:
        return bcrypt.checkpw(p.encode(), h.encode())
    except Exception:
        return False

def make_token(user_id: str, email: str, role: str) -> str:
    payload = {
        "sub": email, "userId": user_id, "role": role,
        "exp": datetime.now(timezone.utc) + timedelta(hours=JWT_EXP_HOURS),
        "iat": datetime.now(timezone.utc),
    }
    return pyjwt.encode(payload, JWT_SECRET, algorithm=JWT_ALG)

def new_id() -> str:
    return str(uuid.uuid4())

def skill_set(csv: Optional[str]):
    if not csv: return set()
    return {s.strip().lower() for s in csv.split(",") if s.strip()}

def skill_match(required: Optional[str], have: Optional[str]) -> int:
    req = skill_set(required)
    if not req: return 100
    got = skill_set(have)
    matched = sum(1 for r in req if r in got)
    return round((matched * 100) / len(req))

async def current_user(request: Request):
    auth = request.headers.get("Authorization", "")
    if not auth.startswith("Bearer "):
        raise HTTPException(status_code=401, detail="Not authenticated")
    token = auth[7:]
    try:
        payload = pyjwt.decode(token, JWT_SECRET, algorithms=[JWT_ALG])
    except pyjwt.ExpiredSignatureError:
        raise HTTPException(status_code=401, detail="Token expired")
    except pyjwt.InvalidTokenError:
        raise HTTPException(status_code=401, detail="Invalid token")
    user = await db.users.find_one({"id": payload.get("userId")}, {"_id": 0})
    if not user or not user.get("active", True):
        raise HTTPException(status_code=401, detail="User not found or inactive")
    return user

async def require_role(request: Request, role: str):
    u = await current_user(request)
    if u["role"] != role:
        raise HTTPException(status_code=403, detail="Access denied")
    return u

async def current_student(request: Request):
    u = await require_role(request, "STUDENT")
    s = await db.students.find_one({"userId": u["id"]}, {"_id": 0})
    if not s:
        raise HTTPException(status_code=404, detail="Student profile not found")
    s["_user"] = u
    return s

async def current_admin(request: Request):
    return await require_role(request, "ADMIN")

# ---------- Schemas ----------
class RegisterIn(BaseModel):
    fullName: str = Field(min_length=1, max_length=120)
    email: EmailStr
    password: str = Field(min_length=6, max_length=100)
    rollNumber: str = Field(min_length=1, max_length=40)
    mobile: Optional[str] = None
    branch: Optional[str] = None
    department: Optional[str] = None
    year: Optional[int] = None
    cgpa: Optional[float] = None

    @field_validator("cgpa")
    @classmethod
    def cgpa_range(cls, v):
        if v is not None and (v < 0 or v > 10):
            raise ValueError("CGPA must be between 0 and 10")
        return v

class LoginIn(BaseModel):
    email: EmailStr
    password: str

class ChangePwIn(BaseModel):
    currentPassword: str
    newPassword: str = Field(min_length=6, max_length=100)

class ResetPwIn(BaseModel):
    email: EmailStr
    newPassword: str = Field(min_length=6, max_length=100)

class ProfileUpdateIn(BaseModel):
    fullName: Optional[str] = None
    mobile: Optional[str] = None
    branch: Optional[str] = None
    department: Optional[str] = None
    year: Optional[int] = None
    cgpa: Optional[float] = None
    skills: Optional[str] = None
    about: Optional[str] = None

class JobIn(BaseModel):
    title: str
    companyName: str
    location: Optional[str] = None
    jobType: Optional[str] = None
    packageOffered: Optional[str] = None
    minCgpa: Optional[float] = None
    eligibleBranches: Optional[str] = None
    eligibleYear: Optional[int] = None
    requiredSkills: Optional[str] = None
    description: Optional[str] = None
    responsibilities: Optional[str] = None
    vacancies: Optional[int] = None
    deadline: Optional[str] = None  # ISO date
    status: Optional[str] = "OPEN"

class AppStatusIn(BaseModel):
    status: str
    note: Optional[str] = None

# ---------- Startup ----------
@app.on_event("startup")
async def startup():
    await db.users.create_index("email", unique=True)
    await db.students.create_index("rollNumber", unique=True)
    await db.students.create_index("userId", unique=True)
    await db.jobs.create_index("status")
    await db.applications.create_index([("studentId", 1), ("jobId", 1)], unique=True)
    # seed admin
    existing = await db.users.find_one({"email": ADMIN_EMAIL.lower()})
    if not existing:
        await db.users.insert_one({
            "id": new_id(),
            "fullName": "Placement Officer",
            "email": ADMIN_EMAIL.lower(),
            "passwordHash": hash_pw(ADMIN_PASSWORD),
            "role": "ADMIN",
            "active": True,
            "createdAt": now_iso(),
        })
    # seed a few jobs on first boot if none exist
    if await db.jobs.count_documents({}) == 0:
        sample = [
            {"title": "Software Engineer", "companyName": "Acme Corp", "location": "Bengaluru",
             "jobType": "Full-time", "packageOffered": "12 LPA", "minCgpa": 7.0,
             "eligibleBranches": "CSE,IT,ECE", "eligibleYear": 2026,
             "requiredSkills": "Java,Spring Boot,MySQL,Git",
             "description": "Backend engineer role focused on Java microservices.",
             "responsibilities": "Design APIs, write tests, deploy services.",
             "vacancies": 5, "deadline": "2027-06-30", "status": "OPEN"},
            {"title": "Frontend Developer", "companyName": "Northwind", "location": "Remote",
             "jobType": "Full-time", "packageOffered": "10 LPA", "minCgpa": 6.5,
             "eligibleBranches": "CSE,IT", "eligibleYear": 2026,
             "requiredSkills": "React,JavaScript,CSS,Git",
             "description": "Build delightful user experiences with React.",
             "responsibilities": "Ship UI, collaborate with designers.",
             "vacancies": 3, "deadline": "2027-07-15", "status": "OPEN"},
            {"title": "Data Analyst Intern", "companyName": "Globex", "location": "Hyderabad",
             "jobType": "Internship", "packageOffered": "40k stipend", "minCgpa": 7.5,
             "eligibleBranches": "CSE,IT,ECE,EEE", "eligibleYear": 2026,
             "requiredSkills": "Python,SQL,Excel",
             "description": "Analyze customer data and build dashboards.",
             "responsibilities": "SQL queries, dashboards, insights.",
             "vacancies": 2, "deadline": "2027-05-31", "status": "OPEN"},
        ]
        for j in sample:
            j["id"] = new_id()
            j["createdAt"] = now_iso()
            j["updatedAt"] = now_iso()
        await db.jobs.insert_many(sample)

@app.on_event("shutdown")
async def shutdown():
    client.close()

# ---------- Health ----------
@api.get("/health")
async def health(): return {"ok": True, "service": "campus-placement-portal-fastapi"}

# ---------- Auth ----------
@api.post("/auth/register")
async def register(body: RegisterIn):
    email = body.email.lower()
    if await db.users.find_one({"email": email}):
        raise HTTPException(status_code=409, detail="Email already registered")
    if await db.students.find_one({"rollNumber": body.rollNumber}):
        raise HTTPException(status_code=409, detail="Roll number already registered")
    uid = new_id()
    sid = new_id()
    await db.users.insert_one({
        "id": uid, "fullName": body.fullName.strip(), "email": email,
        "passwordHash": hash_pw(body.password), "role": "STUDENT",
        "active": True, "createdAt": now_iso(),
    })
    await db.students.insert_one({
        "id": sid, "userId": uid, "rollNumber": body.rollNumber.strip(),
        "mobile": body.mobile, "branch": body.branch, "department": body.department,
        "year": body.year, "cgpa": body.cgpa, "skills": None, "about": None,
        "resumeUrl": None, "profilePictureUrl": None,
        "createdAt": now_iso(), "updatedAt": now_iso(),
    })
    token = make_token(uid, email, "STUDENT")
    return {"token": token, "userId": uid, "fullName": body.fullName, "email": email,
            "role": "STUDENT", "studentId": sid}

@api.post("/auth/login")
async def login(body: LoginIn):
    email = body.email.lower()
    u = await db.users.find_one({"email": email})
    if not u or not verify_pw(body.password, u["passwordHash"]):
        raise HTTPException(status_code=401, detail="Invalid email or password")
    if not u.get("active", True):
        raise HTTPException(status_code=403, detail="Account deactivated")
    sid = None
    if u["role"] == "STUDENT":
        s = await db.students.find_one({"userId": u["id"]})
        sid = s["id"] if s else None
    return {"token": make_token(u["id"], email, u["role"]), "userId": u["id"],
            "fullName": u["fullName"], "email": email, "role": u["role"], "studentId": sid}

@api.post("/auth/logout")
async def logout(): return {"ok": True}

@api.post("/auth/change-password")
async def change_password(body: ChangePwIn, request: Request):
    u = await current_user(request)
    full = await db.users.find_one({"id": u["id"]})
    if not verify_pw(body.currentPassword, full["passwordHash"]):
        raise HTTPException(status_code=400, detail="Current password is incorrect")
    await db.users.update_one({"id": u["id"]}, {"$set": {"passwordHash": hash_pw(body.newPassword)}})
    return {"ok": True}

@api.post("/auth/reset-password")
async def reset_password(body: ResetPwIn):
    """MVP: simulated reset - accepts email + new password, no email link."""
    email = body.email.lower()
    u = await db.users.find_one({"email": email})
    if not u:
        raise HTTPException(status_code=404, detail="No account with that email")
    await db.users.update_one({"email": email}, {"$set": {"passwordHash": hash_pw(body.newPassword)}})
    return {"ok": True, "message": "Password has been reset"}

# ---------- Student helpers ----------
def _clean(d: dict) -> dict: return {k: v for k, v in d.items() if v is not None}

def student_json(s, u):
    return {"id": s["id"], "fullName": u["fullName"], "email": u["email"],
            "rollNumber": s["rollNumber"], "mobile": s.get("mobile"),
            "branch": s.get("branch"), "department": s.get("department"),
            "year": s.get("year"), "cgpa": s.get("cgpa"), "skills": s.get("skills"),
            "about": s.get("about"), "resumeUrl": s.get("resumeUrl"),
            "profilePictureUrl": s.get("profilePictureUrl")}

def completion(s):
    checks = {
        "personal": bool(s.get("_user", {}).get("fullName")) and bool(s.get("mobile")),
        "education": all([s.get("branch"), s.get("department"), s.get("year") is not None, s.get("cgpa") is not None]),
        "skills": bool(s.get("skills")),
        "resume": bool(s.get("resumeUrl")),
        "profilePicture": bool(s.get("profilePictureUrl")),
        "about": bool(s.get("about")),
    }
    done = sum(1 for v in checks.values() if v)
    return {"checks": checks, "percent": round(done * 100 / len(checks))}

def eligibility(s, j) -> Optional[str]:
    if (j.get("status") or "OPEN") != "OPEN": return "Job is closed."
    if j.get("deadline"):
        try:
            if datetime.fromisoformat(j["deadline"]).date() < date.today():
                return "Deadline has passed."
        except Exception: pass
    if j.get("minCgpa") is not None and (s.get("cgpa") is None or float(s["cgpa"]) < float(j["minCgpa"])):
        return f"Minimum CGPA required: {j['minCgpa']}"
    if j.get("eligibleYear") is not None and s.get("year") is not None and int(j["eligibleYear"]) != int(s["year"]):
        return f"Eligible year is {j['eligibleYear']}"
    if j.get("eligibleBranches"):
        allowed = {b.strip().lower() for b in j["eligibleBranches"].split(",") if b.strip()}
        if s.get("branch") and s["branch"].lower() not in allowed:
            return "Your branch is not eligible."
    return None

def job_json_for_student(s, j):
    ineligible = eligibility(s, j)
    return {**{k: j.get(k) for k in ["id","title","companyName","location","jobType","packageOffered",
              "minCgpa","eligibleBranches","eligibleYear","requiredSkills","description","responsibilities",
              "vacancies","deadline","status"]},
            "skillMatch": skill_match(j.get("requiredSkills"), s.get("skills")),
            "eligible": ineligible is None, "ineligibleReason": ineligible}

async def app_json(a):
    j = await db.jobs.find_one({"id": a["jobId"]}, {"_id": 0})
    return {"id": a["id"], "status": a["status"], "skillMatch": a.get("skillMatchPercent"),
            "appliedAt": a.get("appliedAt"),
            "job": {"id": j["id"], "title": j["title"], "companyName": j["companyName"],
                    "packageOffered": j.get("packageOffered"), "location": j.get("location"),
                    "deadline": j.get("deadline")} if j else None}

# ---------- Student endpoints ----------
@api.get("/student/me")
async def student_me(s=Depends(current_student)):
    j = student_json(s, s["_user"]); j["completion"] = completion(s); return j

@api.put("/student/me")
async def student_update(body: ProfileUpdateIn, s=Depends(current_student)):
    upd = _clean(body.model_dump())
    full = upd.pop("fullName", None)
    if full: await db.users.update_one({"id": s["userId"]}, {"$set": {"fullName": full.strip()}})
    if upd:
        upd["updatedAt"] = now_iso()
        await db.students.update_one({"id": s["id"]}, {"$set": upd})
    s2 = await db.students.find_one({"id": s["id"]}, {"_id": 0})
    u2 = await db.users.find_one({"id": s["userId"]}, {"_id": 0})
    return student_json(s2, u2)

@api.post("/student/me/resume")
async def upload_resume(file: UploadFile = File(...), s=Depends(current_student)):
    if file.content_type != "application/pdf":
        raise HTTPException(status_code=415, detail="Only PDF resumes allowed")
    fname = f"{new_id()}.pdf"
    path = UPLOAD_DIR / "resumes" / fname
    path.write_bytes(await file.read())
    url = f"/uploads/resumes/{fname}"
    await db.students.update_one({"id": s["id"]}, {"$set": {"resumeUrl": url, "updatedAt": now_iso()}})
    return {"resumeUrl": url}

@api.post("/student/me/avatar")
async def upload_avatar(file: UploadFile = File(...), s=Depends(current_student)):
    if file.content_type not in ("image/png", "image/jpeg", "image/jpg", "image/webp"):
        raise HTTPException(status_code=415, detail="Only PNG/JPG/WEBP images allowed")
    ext = file.content_type.split("/")[-1].replace("jpeg", "jpg")
    fname = f"{new_id()}.{ext}"
    path = UPLOAD_DIR / "avatars" / fname
    path.write_bytes(await file.read())
    url = f"/uploads/avatars/{fname}"
    await db.students.update_one({"id": s["id"]}, {"$set": {"profilePictureUrl": url, "updatedAt": now_iso()}})
    return {"profilePictureUrl": url}

@api.get("/student/jobs")
async def list_jobs(q: Optional[str] = None, location: Optional[str] = None, jobType: Optional[str] = None,
                    page: int = 0, size: int = 12, s=Depends(current_student)):
    query = {"status": "OPEN"}
    if q: query["$or"] = [{"title": {"$regex": q, "$options": "i"}},
                          {"companyName": {"$regex": q, "$options": "i"}},
                          {"requiredSkills": {"$regex": q, "$options": "i"}}]
    if location: query["location"] = {"$regex": location, "$options": "i"}
    if jobType: query["jobType"] = {"$regex": f"^{jobType}$", "$options": "i"}
    total = await db.jobs.count_documents(query)
    cur = db.jobs.find(query, {"_id": 0}).sort("createdAt", -1).skip(page * size).limit(size)
    items = [job_json_for_student(s, j) async for j in cur]
    return {"items": items, "total": total, "page": page, "size": size}

@api.get("/student/jobs/{jid}")
async def job_detail(jid: str, s=Depends(current_student)):
    j = await db.jobs.find_one({"id": jid}, {"_id": 0})
    if not j: raise HTTPException(status_code=404, detail="Job not found")
    return job_json_for_student(s, j)

@api.post("/student/jobs/{jid}/apply")
async def apply(jid: str, s=Depends(current_student)):
    j = await db.jobs.find_one({"id": jid}, {"_id": 0})
    if not j: raise HTTPException(status_code=404, detail="Job not found")
    reason = eligibility(s, j)
    if reason: raise HTTPException(status_code=400, detail=f"You are not eligible. {reason}")
    if await db.applications.find_one({"studentId": s["id"], "jobId": jid}):
        raise HTTPException(status_code=409, detail="Already applied")
    a = {"id": new_id(), "studentId": s["id"], "jobId": jid, "status": "APPLIED",
         "skillMatchPercent": skill_match(j.get("requiredSkills"), s.get("skills")),
         "note": None, "appliedAt": now_iso(), "updatedAt": now_iso()}
    await db.applications.insert_one(a)
    a.pop("_id", None)
    return await app_json(a)

@api.get("/student/applications")
async def my_apps(s=Depends(current_student)):
    cur = db.applications.find({"studentId": s["id"]}, {"_id": 0}).sort("appliedAt", -1)
    return [await app_json(a) async for a in cur]

@api.delete("/student/applications/{aid}")
async def withdraw(aid: str, s=Depends(current_student)):
    a = await db.applications.find_one({"id": aid}, {"_id": 0})
    if not a: raise HTTPException(status_code=404, detail="Application not found")
    if a["studentId"] != s["id"]: raise HTTPException(status_code=403, detail="Not your application")
    if a["status"] in ("SELECTED", "REJECTED"):
        raise HTTPException(status_code=400, detail="Cannot withdraw once final decision is made")
    await db.applications.update_one({"id": aid}, {"$set": {"status": "WITHDRAWN", "updatedAt": now_iso()}})
    return {"ok": True}

@api.get("/student/dashboard")
async def student_dashboard(s=Depends(current_student)):
    apps = await db.applications.find({"studentId": s["id"]}, {"_id": 0}).sort("appliedAt", -1).to_list(1000)
    applied = len(apps)
    shortlisted = sum(1 for a in apps if a["status"] == "SHORTLISTED")
    selected = sum(1 for a in apps if a["status"] == "SELECTED")
    open_jobs = await db.jobs.find({"status": "OPEN"}, {"_id": 0}).to_list(200)
    eligible = sum(1 for j in open_jobs if eligibility(s, j) is None)
    recent = [await app_json(a) for a in apps[:5]]
    return {"applied": applied, "shortlisted": shortlisted, "selected": selected,
            "eligibleJobs": eligible, "completion": completion(s), "recentApplications": recent}

# ---------- Admin endpoints ----------
@api.get("/admin/dashboard")
async def admin_dashboard(u=Depends(current_admin)):
    total_students = await db.students.count_documents({})
    total_jobs = await db.jobs.count_documents({})
    open_jobs = await db.jobs.count_documents({"status": "OPEN"})
    closed_jobs = await db.jobs.count_documents({"status": "CLOSED"})
    total_apps = await db.applications.count_documents({})
    selected = await db.applications.count_documents({"status": "SELECTED"})
    shortlisted = await db.applications.count_documents({"status": "SHORTLISTED"})
    rejected = await db.applications.count_documents({"status": "REJECTED"})
    return {"totalStudents": total_students, "totalJobs": total_jobs, "openJobs": open_jobs,
            "closedJobs": closed_jobs, "totalApplications": total_apps,
            "selectedCount": selected, "shortlistedCount": shortlisted, "rejectedCount": rejected}

@api.get("/admin/students")
async def admin_students(q: Optional[str] = None, page: int = 0, size: int = 20, u=Depends(current_admin)):
    users_by_id = {}
    query = {}
    if q:
        # match roll/skills/dept/name (name is on users -> fetch matching users first)
        u_ids = [x["id"] async for x in db.users.find({"fullName": {"$regex": q, "$options": "i"}}, {"id": 1})]
        query["$or"] = [
            {"rollNumber": {"$regex": q, "$options": "i"}},
            {"skills": {"$regex": q, "$options": "i"}},
            {"department": {"$regex": q, "$options": "i"}},
            {"userId": {"$in": u_ids}},
        ]
    total = await db.students.count_documents(query)
    cur = db.students.find(query, {"_id": 0}).sort("createdAt", -1).skip(page*size).limit(size)
    items = []
    async for s in cur:
        usr = await db.users.find_one({"id": s["userId"]}, {"_id": 0})
        items.append({"id": s["id"], "fullName": usr["fullName"], "email": usr["email"],
                      "active": usr.get("active", True), "rollNumber": s["rollNumber"],
                      "branch": s.get("branch"), "department": s.get("department"),
                      "year": s.get("year"), "cgpa": s.get("cgpa"), "skills": s.get("skills")})
    return {"items": items, "total": total, "page": page, "size": size}

@api.patch("/admin/students/{sid}/active")
async def set_active(sid: str, active: bool, u=Depends(current_admin)):
    s = await db.students.find_one({"id": sid}, {"_id": 0})
    if not s: raise HTTPException(status_code=404, detail="Student not found")
    await db.users.update_one({"id": s["userId"]}, {"$set": {"active": active}})
    return {"ok": True, "active": active}

@api.delete("/admin/students/{sid}")
async def del_student(sid: str, u=Depends(current_admin)):
    s = await db.students.find_one({"id": sid}, {"_id": 0})
    if not s: raise HTTPException(status_code=404, detail="Student not found")
    await db.applications.delete_many({"studentId": sid})
    await db.students.delete_one({"id": sid})
    await db.users.delete_one({"id": s["userId"]})
    return {"ok": True}

@api.get("/admin/jobs")
async def admin_jobs(q: Optional[str] = None, status: Optional[str] = None,
                     page: int = 0, size: int = 20, u=Depends(current_admin)):
    query = {}
    if q: query["$or"] = [{"title": {"$regex": q, "$options": "i"}},
                          {"companyName": {"$regex": q, "$options": "i"}},
                          {"requiredSkills": {"$regex": q, "$options": "i"}}]
    if status: query["status"] = status
    total = await db.jobs.count_documents(query)
    items = await db.jobs.find(query, {"_id": 0}).sort("createdAt", -1).skip(page*size).limit(size).to_list(size)
    return {"items": items, "total": total, "page": page, "size": size}

@api.post("/admin/jobs")
async def create_job(body: JobIn, u=Depends(current_admin)):
    doc = body.model_dump()
    doc["id"] = new_id(); doc["createdAt"] = now_iso(); doc["updatedAt"] = now_iso()
    if not doc.get("status"): doc["status"] = "OPEN"
    await db.jobs.insert_one(doc)
    doc.pop("_id", None)
    return doc

@api.put("/admin/jobs/{jid}")
async def update_job(jid: str, body: JobIn, u=Depends(current_admin)):
    if not await db.jobs.find_one({"id": jid}): raise HTTPException(status_code=404, detail="Job not found")
    upd = body.model_dump(); upd["updatedAt"] = now_iso()
    await db.jobs.update_one({"id": jid}, {"$set": upd})
    return await db.jobs.find_one({"id": jid}, {"_id": 0})

@api.delete("/admin/jobs/{jid}")
async def delete_job(jid: str, u=Depends(current_admin)):
    await db.applications.delete_many({"jobId": jid})
    r = await db.jobs.delete_one({"id": jid})
    if not r.deleted_count: raise HTTPException(status_code=404, detail="Job not found")
    return {"ok": True}

@api.post("/admin/jobs/{jid}/close")
async def close_job(jid: str, u=Depends(current_admin)):
    r = await db.jobs.update_one({"id": jid}, {"$set": {"status": "CLOSED", "updatedAt": now_iso()}})
    if not r.matched_count: raise HTTPException(status_code=404, detail="Job not found")
    return await db.jobs.find_one({"id": jid}, {"_id": 0})

@api.get("/admin/jobs/{jid}/applications")
async def job_applications(jid: str, page: int = 0, size: int = 20, u=Depends(current_admin)):
    total = await db.applications.count_documents({"jobId": jid})
    cur = db.applications.find({"jobId": jid}, {"_id": 0}).sort("appliedAt", -1).skip(page*size).limit(size)
    items = []
    async for a in cur:
        stud = await db.students.find_one({"id": a["studentId"]}, {"_id": 0})
        usr = await db.users.find_one({"id": stud["userId"]}, {"_id": 0}) if stud else None
        job = await db.jobs.find_one({"id": a["jobId"]}, {"_id": 0})
        items.append({"id": a["id"], "status": a["status"], "skillMatch": a.get("skillMatchPercent"),
                      "appliedAt": a.get("appliedAt"),
                      "student": {"id": stud["id"], "fullName": usr["fullName"] if usr else "",
                                  "rollNumber": stud["rollNumber"], "cgpa": stud.get("cgpa"),
                                  "branch": stud.get("branch")} if stud else None,
                      "job": {"id": job["id"], "title": job["title"], "companyName": job["companyName"]} if job else None})
    return {"items": items, "total": total, "page": page, "size": size}

@api.patch("/admin/applications/{aid}/status")
async def update_status(aid: str, body: AppStatusIn, u=Depends(current_admin)):
    allowed = {"APPLIED","UNDER_REVIEW","SHORTLISTED","SELECTED","REJECTED","WITHDRAWN"}
    if body.status not in allowed: raise HTTPException(status_code=400, detail="Invalid status")
    upd = {"status": body.status, "updatedAt": now_iso()}
    if body.note is not None: upd["note"] = body.note
    r = await db.applications.update_one({"id": aid}, {"$set": upd})
    if not r.matched_count: raise HTTPException(status_code=404, detail="Application not found")
    a = await db.applications.find_one({"id": aid}, {"_id": 0})
    stud = await db.students.find_one({"id": a["studentId"]}, {"_id": 0})
    usr = await db.users.find_one({"id": stud["userId"]}, {"_id": 0}) if stud else None
    job = await db.jobs.find_one({"id": a["jobId"]}, {"_id": 0})
    return {"id": a["id"], "status": a["status"], "skillMatch": a.get("skillMatchPercent"),
            "appliedAt": a.get("appliedAt"),
            "student": {"id": stud["id"], "fullName": usr["fullName"] if usr else "",
                        "rollNumber": stud["rollNumber"], "cgpa": stud.get("cgpa"),
                        "branch": stud.get("branch")} if stud else None,
            "job": {"id": job["id"], "title": job["title"], "companyName": job["companyName"]} if job else None}

# ---------- Register router & CORS ----------
app.include_router(api)

app.add_middleware(
    CORSMiddleware,
    allow_credentials=True,
    allow_origins=os.environ.get("CORS_ORIGINS", "*").split(","),
    allow_methods=["*"], allow_headers=["*"],
)

@app.exception_handler(HTTPException)
async def http_exc_handler(request: Request, exc: HTTPException):
    return JSONResponse(status_code=exc.status_code, content={"status": exc.status_code, "message": exc.detail})
