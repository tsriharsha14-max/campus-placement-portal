import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import api, { errMsg, FILES } from "../lib/api";
import { CheckCircle2, XCircle, Briefcase, Calendar, MapPin, IndianRupee, Users2 } from "lucide-react";

function StatusBadge({ status }) {
  const map = { APPLIED: "badge-primary", UNDER_REVIEW: "badge-warning", SHORTLISTED: "badge-warning",
    SELECTED: "badge-success", REJECTED: "badge-danger", WITHDRAWN: "badge" };
  return <span className={`badge ${map[status] || "badge"}`}>{status}</span>;
}

export function StudentDashboard() {
  const [d, setD] = useState(null);
  const [err, setErr] = useState("");
  useEffect(() => { api.get("/student/dashboard").then(r => setD(r.data)).catch(e => setErr(errMsg(e))); }, []);
  if (err) return <div className="badge badge-danger">{err}</div>;
  if (!d) return <div className="spinner"/>;
  const stats = [
    { label: "Jobs Applied", value: d.applied, testid: "stat-applied" },
    { label: "Eligible Jobs", value: d.eligibleJobs, testid: "stat-eligible" },
    { label: "Shortlisted", value: d.shortlisted, testid: "stat-shortlisted" },
    { label: "Selected", value: d.selected, testid: "stat-selected" },
  ];
  const pct = d.completion?.percent ?? 0;
  return (
    <div className="fade-up">
      <div className="h1">Welcome back</div>
      <div className="text-muted mb-4">Here's a snapshot of your placement journey.</div>
      <div className="grid grid-4">
        {stats.map((s, i) => (
          <div key={i} className="card stat" data-testid={s.testid}>
            <span className="label">{s.label}</span><span className="value">{s.value}</span>
          </div>
        ))}
      </div>

      <div className="grid grid-2 mt-4">
        <div className="card card-pad" data-testid="card-completion">
          <div className="flex between"><div className="h2">Profile Completion</div><div className="badge badge-primary">{pct}%</div></div>
          <div className="progress mt-3"><span style={{ width: `${pct}%` }}/></div>
          <div className="grid mt-3" style={{ gap: 8 }}>
            {Object.entries(d.completion?.checks || {}).map(([k, v]) => (
              <div key={k} className="flex between" style={{ fontSize: 14 }}>
                <span style={{ textTransform: "capitalize" }}>{k.replace(/([A-Z])/g, " $1")}</span>
                {v ? <CheckCircle2 size={18} color="hsl(var(--success))"/> : <XCircle size={18} color="hsl(var(--danger))"/>}
              </div>
            ))}
          </div>
          <Link to="/student/profile" className="btn btn-outline mt-3">Complete your profile</Link>
        </div>

        <div className="card card-pad" data-testid="card-recent-apps">
          <div className="h2 mb-3">Recent Applications</div>
          {(!d.recentApplications || d.recentApplications.length === 0) && <div className="text-muted">No applications yet. <Link to="/student/jobs">Browse jobs</Link>.</div>}
          {d.recentApplications?.map(a => (
            <div key={a.id} className="flex between mb-2" style={{ paddingBottom: 8, borderBottom: "1px solid hsl(var(--border))" }}>
              <div>
                <div style={{ fontWeight: 600 }}>{a.job?.title}</div>
                <div className="text-muted" style={{ fontSize: 13 }}>{a.job?.companyName}</div>
              </div>
              <StatusBadge status={a.status}/>
            </div>
          ))}
        </div>
      </div>
    </div>
  );
}

export function StudentProfile() {
  const [me, setMe] = useState(null);
  const [msg, setMsg] = useState(""); const [err, setErr] = useState("");
  useEffect(() => { api.get("/student/me").then(r => setMe(r.data)).catch(e => setErr(errMsg(e))); }, []);
  const save = async (e) => {
    e.preventDefault(); setMsg(""); setErr("");
    try { const { data } = await api.put("/student/me", {
      fullName: me.fullName, mobile: me.mobile, branch: me.branch, department: me.department,
      year: Number(me.year), cgpa: Number(me.cgpa), skills: me.skills, about: me.about,
    }); setMe({ ...data, completion: me.completion }); setMsg("Profile updated"); }
    catch (ex) { setErr(errMsg(ex)); }
  };
  const uploadResume = async (e) => {
    const f = e.target.files?.[0]; if (!f) return;
    try { const fd = new FormData(); fd.append("file", f);
      const { data } = await api.post("/student/me/resume", fd, { headers: { "Content-Type": "multipart/form-data" }});
      setMe({ ...me, resumeUrl: data.resumeUrl }); setMsg("Resume uploaded"); }
    catch (ex) { setErr(errMsg(ex)); }
  };
  if (err && !me) return <div className="badge badge-danger">{err}</div>;
  if (!me) return <div className="spinner"/>;
  const set = (k) => (e) => setMe({ ...me, [k]: e.target.value });
  return (
    <div className="fade-up">
      <div className="h1 mb-1">My Profile</div>
      <div className="text-muted mb-4">Keep this up to date — companies see it when they screen applicants.</div>
      <form onSubmit={save} className="card card-pad grid grid-2" style={{ gap: 14 }} data-testid="profile-form">
        <div className="field"><label>Full Name</label><input className="input" value={me.fullName || ""} onChange={set("fullName")} data-testid="prof-fullName"/></div>
        <div className="field"><label>Email</label><input className="input" value={me.email} disabled/></div>
        <div className="field"><label>Roll Number</label><input className="input" value={me.rollNumber} disabled/></div>
        <div className="field"><label>Mobile</label><input className="input" value={me.mobile || ""} onChange={set("mobile")} data-testid="prof-mobile"/></div>
        <div className="field"><label>Branch</label><input className="input" value={me.branch || ""} onChange={set("branch")} data-testid="prof-branch"/></div>
        <div className="field"><label>Department</label><input className="input" value={me.department || ""} onChange={set("department")}/></div>
        <div className="field"><label>Graduation Year</label><input type="number" className="input" value={me.year || ""} onChange={set("year")}/></div>
        <div className="field"><label>CGPA</label><input type="number" step="0.01" min="0" max="10" className="input" value={me.cgpa || ""} onChange={set("cgpa")} data-testid="prof-cgpa"/></div>
        <div className="field" style={{ gridColumn: "1/-1" }}>
          <label>Skills (comma separated, e.g. Java, Spring Boot, MySQL)</label>
          <input className="input" value={me.skills || ""} onChange={set("skills")} data-testid="prof-skills"/>
        </div>
        <div className="field" style={{ gridColumn: "1/-1" }}>
          <label>About</label><textarea className="textarea" value={me.about || ""} onChange={set("about")}/>
        </div>
        <div style={{ gridColumn: "1/-1" }} className="flex between">
          <label className="btn btn-outline" style={{ cursor: "pointer" }}>
            Upload Resume (PDF)
            <input type="file" accept="application/pdf" onChange={uploadResume} style={{ display: "none" }} data-testid="prof-resume"/>
          </label>
          {me.resumeUrl && <a className="btn btn-ghost" href={`${FILES}${me.resumeUrl}`} target="_blank" rel="noreferrer" data-testid="prof-resume-link">View current resume</a>}
        </div>
        {msg && <div className="badge badge-success" style={{ gridColumn: "1/-1" }} data-testid="prof-msg">{msg}</div>}
        {err && <div className="badge badge-danger" style={{ gridColumn: "1/-1" }}>{err}</div>}
        <button className="btn btn-primary" style={{ gridColumn: "1/-1" }} data-testid="prof-save">Save Changes</button>
      </form>
    </div>
  );
}

function JobCard({ j, onApply }) {
  const chip = j.eligible ? <span className="badge badge-success">Eligible</span> : <span className="badge badge-danger" title={j.ineligibleReason}>Not eligible</span>;
  return (
    <div className="card card-pad fade-up" data-testid={`job-${j.id}`}>
      <div className="flex between">
        <div>
          <div className="h2">{j.title}</div>
          <div className="text-muted" style={{ fontSize: 14 }}>{j.companyName}</div>
        </div>
        <div className="text-center">
          <div className="badge badge-primary">{j.skillMatch}% match</div>
          <div className="mt-1">{chip}</div>
        </div>
      </div>
      <div className="mt-3 flex gap-3" style={{ flexWrap: "wrap", fontSize: 13, color: "hsl(var(--muted))" }}>
        <span><MapPin size={13}/> {j.location || "-"}</span>
        <span><Briefcase size={13}/> {j.jobType || "-"}</span>
        <span><IndianRupee size={13}/> {j.packageOffered || "-"}</span>
        <span><Calendar size={13}/> deadline {j.deadline || "-"}</span>
        <span><Users2 size={13}/> {j.vacancies ?? "-"} vacancies</span>
      </div>
      {j.requiredSkills && <div className="mt-2">{j.requiredSkills.split(",").map(s => <span key={s} className="tag">{s.trim()}</span>)}</div>}
      <div className="flex between mt-3">
        <div className="text-muted" style={{ fontSize: 13 }}>Min CGPA {j.minCgpa || "-"} · Year {j.eligibleYear || "any"}</div>
        <button className="btn btn-primary btn-sm" disabled={!j.eligible} onClick={() => onApply(j)} data-testid={`apply-${j.id}`}>Apply</button>
      </div>
      {!j.eligible && j.ineligibleReason && <div className="mt-2 text-muted" style={{ fontSize: 12 }}>You are not eligible. {j.ineligibleReason}</div>}
    </div>
  );
}

export function StudentJobs() {
  const [items, setItems] = useState([]);
  const [q, setQ] = useState(""); const [jt, setJt] = useState("");
  const [msg, setMsg] = useState(""); const [err, setErr] = useState("");
  const load = () => api.get("/student/jobs", { params: { q: q || undefined, jobType: jt || undefined } }).then(r => setItems(r.data.items)).catch(e => setErr(errMsg(e)));
  useEffect(() => { load(); /* eslint-disable-next-line */ }, []);
  const apply = async (j) => {
    setMsg(""); setErr("");
    try { await api.post(`/student/jobs/${j.id}/apply`); setMsg(`Applied to ${j.title}`); load(); }
    catch (ex) { setErr(errMsg(ex)); }
  };
  return (
    <div className="fade-up">
      <div className="h1 mb-1">Open Jobs</div>
      <div className="text-muted mb-3">Search, filter, and apply in a click.</div>
      <div className="flex gap-2 mb-3" style={{ flexWrap: "wrap" }}>
        <input className="input" placeholder="Search title, company, skill" value={q} onChange={e => setQ(e.target.value)} style={{ maxWidth: 320 }} data-testid="jobs-search"/>
        <select className="select" value={jt} onChange={e => setJt(e.target.value)} style={{ maxWidth: 200 }} data-testid="jobs-type">
          <option value="">All types</option><option>Full-time</option><option>Internship</option><option>Contract</option>
        </select>
        <button className="btn btn-primary" onClick={load} data-testid="jobs-apply-filter">Search</button>
      </div>
      {msg && <div className="badge badge-success mb-2" data-testid="jobs-msg">{msg}</div>}
      {err && <div className="badge badge-danger mb-2" data-testid="jobs-err">{err}</div>}
      <div className="grid grid-2">
        {items.map(j => <JobCard key={j.id} j={j} onApply={apply}/>)}
        {items.length === 0 && <div className="text-muted">No jobs match your filters.</div>}
      </div>
    </div>
  );
}

export function StudentApplications() {
  const [rows, setRows] = useState([]); const [err, setErr] = useState("");
  const load = () => { api.get("/student/applications").then(r => setRows(r.data)).catch(e => setErr(errMsg(e))); };
  useEffect(() => { load(); }, []);
  const withdraw = async (id) => {
    if (!window.confirm("Withdraw this application?")) return;
    try { await api.delete(`/student/applications/${id}`); load(); }
    catch (ex) { setErr(errMsg(ex)); }
  };
  return (
    <div className="fade-up">
      <div className="h1 mb-3">My Applications</div>
      {err && <div className="badge badge-danger mb-2">{err}</div>}
      <div className="card" style={{ overflowX: "auto" }}>
        <table className="table" data-testid="apps-table">
          <thead><tr><th>Job</th><th>Company</th><th>Applied</th><th>Match</th><th>Status</th><th></th></tr></thead>
          <tbody>
            {rows.map(a => (
              <tr key={a.id}>
                <td>{a.job?.title}</td><td>{a.job?.companyName}</td>
                <td>{a.appliedAt?.slice(0, 10)}</td>
                <td>{a.skillMatch}%</td>
                <td><StatusBadge status={a.status}/></td>
                <td>{["APPLIED","UNDER_REVIEW","SHORTLISTED"].includes(a.status) && <button className="btn btn-ghost btn-sm" onClick={() => withdraw(a.id)} data-testid={`withdraw-${a.id}`}>Withdraw</button>}</td>
              </tr>
            ))}
            {rows.length === 0 && <tr><td colSpan={6} className="text-muted text-center" style={{ padding: 20 }}>No applications yet.</td></tr>}
          </tbody>
        </table>
      </div>
    </div>
  );
}
