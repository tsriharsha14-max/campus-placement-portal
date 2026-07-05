import { useEffect, useState } from "react";
import api, { errMsg } from "../lib/api";
import { Plus, Trash2, Edit3, XCircle } from "lucide-react";

export function AdminDashboard() {
  const [d, setD] = useState(null);
  useEffect(() => { api.get("/admin/dashboard").then(r => setD(r.data)); }, []);
  if (!d) return <div className="spinner"/>;
  const cards = [
    { l: "Students", v: d.totalStudents, id: "stat-students" },
    { l: "Total Jobs", v: d.totalJobs, id: "stat-jobs" },
    { l: "Open", v: d.openJobs, id: "stat-open" },
    { l: "Applications", v: d.totalApplications, id: "stat-apps" },
    { l: "Shortlisted", v: d.shortlistedCount, id: "stat-shortlisted" },
    { l: "Selected", v: d.selectedCount, id: "stat-selected" },
    { l: "Rejected", v: d.rejectedCount, id: "stat-rejected" },
    { l: "Closed Jobs", v: d.closedJobs, id: "stat-closed" },
  ];
  return (
    <div className="fade-up">
      <div className="h1 mb-1">Placement Overview</div>
      <div className="text-muted mb-4">Live snapshot of drives, applicants and outcomes.</div>
      <div className="grid grid-4">
        {cards.map(c => (
          <div key={c.l} className="card stat" data-testid={c.id}>
            <span className="label">{c.l}</span><span className="value">{c.v}</span>
          </div>
        ))}
      </div>
    </div>
  );
}

const emptyJob = { title: "", companyName: "", location: "", jobType: "Full-time",
  packageOffered: "", minCgpa: 6, eligibleBranches: "", eligibleYear: 2026,
  requiredSkills: "", description: "", responsibilities: "", vacancies: 1, deadline: "", status: "OPEN" };

export function AdminJobs() {
  const [items, setItems] = useState([]); const [q, setQ] = useState(""); const [status, setStatus] = useState("");
  const [showForm, setShowForm] = useState(false); const [editing, setEditing] = useState(null);
  const [form, setForm] = useState(emptyJob); const [err, setErr] = useState(""); const [msg, setMsg] = useState("");
  const load = () => api.get("/admin/jobs", { params: { q: q || undefined, status: status || undefined } })
    .then(r => setItems(r.data.items)).catch(e => setErr(errMsg(e)));
  useEffect(() => { load(); /* eslint-disable-next-line */ }, []);
  const startNew = () => { setEditing(null); setForm(emptyJob); setShowForm(true); };
  const startEdit = (j) => { setEditing(j.id); setForm({ ...emptyJob, ...j, deadline: j.deadline || "" }); setShowForm(true); };
  const save = async (e) => {
    e.preventDefault(); setErr(""); setMsg("");
    const payload = { ...form,
      minCgpa: form.minCgpa === "" ? null : Number(form.minCgpa),
      eligibleYear: form.eligibleYear === "" ? null : Number(form.eligibleYear),
      vacancies: form.vacancies === "" ? null : Number(form.vacancies),
      deadline: form.deadline || null };
    try {
      if (editing) await api.put(`/admin/jobs/${editing}`, payload);
      else await api.post("/admin/jobs", payload);
      setMsg(editing ? "Job updated" : "Job created"); setShowForm(false); load();
    } catch (ex) { setErr(errMsg(ex)); }
  };
  const del = async (id) => { if (!window.confirm("Delete this job?")) return; await api.delete(`/admin/jobs/${id}`); load(); };
  const close = async (id) => { await api.post(`/admin/jobs/${id}/close`); load(); };

  return (
    <div className="fade-up">
      <div className="flex between mb-3">
        <div><div className="h1">Manage Jobs</div><div className="text-muted">Create postings on behalf of recruiters.</div></div>
        <button className="btn btn-primary" onClick={startNew} data-testid="admin-new-job"><Plus size={14}/> New Job</button>
      </div>
      <div className="flex gap-2 mb-3" style={{ flexWrap: "wrap" }}>
        <input className="input" placeholder="Search title/company/skill" value={q} onChange={e => setQ(e.target.value)} style={{ maxWidth: 320 }} data-testid="admin-jobs-search"/>
        <select className="select" value={status} onChange={e => setStatus(e.target.value)} style={{ maxWidth: 200 }} data-testid="admin-jobs-status">
          <option value="">All statuses</option><option>OPEN</option><option>CLOSED</option>
        </select>
        <button className="btn btn-primary" onClick={load}>Search</button>
      </div>
      {msg && <div className="badge badge-success mb-2">{msg}</div>}
      {err && <div className="badge badge-danger mb-2">{err}</div>}

      <div className="card" style={{ overflowX: "auto" }}>
        <table className="table" data-testid="admin-jobs-table">
          <thead><tr><th>Title</th><th>Company</th><th>Package</th><th>Status</th><th>Deadline</th><th></th></tr></thead>
          <tbody>
            {items.map(j => (
              <tr key={j.id}>
                <td>{j.title}</td><td>{j.companyName}</td><td>{j.packageOffered || "-"}</td>
                <td><span className={`badge ${j.status === "OPEN" ? "badge-success" : "badge"}`}>{j.status}</span></td>
                <td>{j.deadline || "-"}</td>
                <td className="flex gap-1">
                  <button className="btn btn-ghost btn-sm" onClick={() => startEdit(j)} data-testid={`edit-job-${j.id}`}><Edit3 size={12}/></button>
                  {j.status === "OPEN" && <button className="btn btn-ghost btn-sm" onClick={() => close(j.id)} data-testid={`close-job-${j.id}`}><XCircle size={12}/></button>}
                  <button className="btn btn-ghost btn-sm" onClick={() => del(j.id)} data-testid={`del-job-${j.id}`}><Trash2 size={12}/></button>
                </td>
              </tr>
            ))}
            {items.length === 0 && <tr><td colSpan={6} className="text-muted text-center" style={{ padding: 20 }}>No jobs yet. Create one to get started.</td></tr>}
          </tbody>
        </table>
      </div>

      {showForm && (
        <div style={{ position: "fixed", inset: 0, background: "rgba(0,0,0,.45)", display: "grid", placeItems: "center", zIndex: 50 }} onClick={() => setShowForm(false)}>
          <div className="card card-pad" style={{ maxWidth: 720, width: "94%" }} onClick={e => e.stopPropagation()} data-testid="job-form">
            <div className="h2 mb-3">{editing ? "Edit Job" : "New Job"}</div>
            <form onSubmit={save} className="grid grid-2" style={{ gap: 12 }}>
              {[
                ["title","Title"],["companyName","Company"],["location","Location"],["jobType","Type"],
                ["packageOffered","Package"],["minCgpa","Min CGPA","number"],
                ["eligibleBranches","Eligible Branches (csv)"],["eligibleYear","Eligible Year","number"],
                ["requiredSkills","Required Skills (csv)"],["vacancies","Vacancies","number"],
                ["deadline","Deadline (YYYY-MM-DD)"]
              ].map(([k, label, type]) => (
                <div className="field" key={k}><label>{label}</label>
                  <input className="input" type={type || "text"} value={form[k] ?? ""} onChange={e => setForm({ ...form, [k]: e.target.value })} data-testid={`job-${k}`}/>
                </div>
              ))}
              <div className="field" style={{ gridColumn: "1/-1" }}><label>Description</label><textarea className="textarea" value={form.description || ""} onChange={e => setForm({ ...form, description: e.target.value })}/></div>
              <div className="field" style={{ gridColumn: "1/-1" }}><label>Responsibilities</label><textarea className="textarea" value={form.responsibilities || ""} onChange={e => setForm({ ...form, responsibilities: e.target.value })}/></div>
              <div className="field"><label>Status</label>
                <select className="select" value={form.status} onChange={e => setForm({ ...form, status: e.target.value })}>
                  <option>OPEN</option><option>CLOSED</option>
                </select></div>
              <div style={{ gridColumn: "1/-1" }} className="flex gap-2">
                <button type="button" className="btn btn-ghost" onClick={() => setShowForm(false)}>Cancel</button>
                <button className="btn btn-primary" data-testid="job-save">{editing ? "Save" : "Create Job"}</button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
}

export function AdminStudents() {
  const [items, setItems] = useState([]); const [q, setQ] = useState("");
  const load = () => api.get("/admin/students", { params: { q: q || undefined } }).then(r => setItems(r.data.items));
  useEffect(() => { load(); /* eslint-disable-next-line */ }, []);
  const setActive = async (s, v) => { await api.patch(`/admin/students/${s.id}/active`, null, { params: { active: v } }); load(); };
  const del = async (s) => { if (!window.confirm("Delete student?")) return; await api.delete(`/admin/students/${s.id}`); load(); };
  return (
    <div className="fade-up">
      <div className="h1 mb-1">Students</div>
      <div className="text-muted mb-3">Search, deactivate, or remove records.</div>
      <div className="flex gap-2 mb-3">
        <input className="input" placeholder="Search name/roll/skill/department" value={q} onChange={e => setQ(e.target.value)} style={{ maxWidth: 320 }} data-testid="admin-students-search"/>
        <button className="btn btn-primary" onClick={load}>Search</button>
      </div>
      <div className="card" style={{ overflowX: "auto" }}>
        <table className="table" data-testid="admin-students-table">
          <thead><tr><th>Name</th><th>Roll</th><th>Branch</th><th>Year</th><th>CGPA</th><th>Skills</th><th>Status</th><th></th></tr></thead>
          <tbody>
            {items.map(s => (
              <tr key={s.id}>
                <td>{s.fullName}<div className="text-muted" style={{ fontSize: 12 }}>{s.email}</div></td>
                <td>{s.rollNumber}</td><td>{s.branch || "-"}</td><td>{s.year || "-"}</td><td>{s.cgpa ?? "-"}</td>
                <td style={{ maxWidth: 240 }}><div style={{ fontSize: 12 }} className="text-muted">{s.skills || "-"}</div></td>
                <td>{s.active ? <span className="badge badge-success">Active</span> : <span className="badge badge-danger">Inactive</span>}</td>
                <td className="flex gap-1">
                  <button className="btn btn-ghost btn-sm" onClick={() => setActive(s, !s.active)} data-testid={`toggle-${s.id}`}>{s.active ? "Deactivate" : "Activate"}</button>
                  <button className="btn btn-ghost btn-sm" onClick={() => del(s)} data-testid={`del-student-${s.id}`}><Trash2 size={12}/></button>
                </td>
              </tr>
            ))}
            {items.length === 0 && <tr><td colSpan={8} className="text-muted text-center" style={{ padding: 20 }}>No students yet.</td></tr>}
          </tbody>
        </table>
      </div>
    </div>
  );
}
