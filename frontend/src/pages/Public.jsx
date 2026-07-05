import { Link, Navigate } from "react-router-dom";
import { useState } from "react";
import { useAuth } from "../lib/auth";
import { errMsg } from "../lib/api";
import { GraduationCap, Building2, TrendingUp, Trophy, Sparkles } from "lucide-react";

export function Landing() {
  const { user } = useAuth();
  return (
    <>
      <section className="hero">
        <div className="container">
          <span className="eyebrow"><Sparkles size={12} style={{ marginRight: 6 }}/> Placement Cell · Batch 2026</span>
          <h1>Where <span style={{ color: "hsl(var(--primary))" }}>talent</span> meets<br/> opportunity, on campus.</h1>
          <p className="lead">A single hub for students to build a stellar profile and for the placement office to run drives, review applications, and land life-changing roles.</p>
          <div className="cta">
            {!user && <><Link to="/register" className="btn btn-primary" data-testid="hero-register">Get Started — I'm a Student</Link>
              <Link to="/login" className="btn btn-outline" data-testid="hero-login">Sign In</Link></>}
            {user && <Link to={user.role === "ADMIN" ? "/admin" : "/student"} className="btn btn-primary" data-testid="hero-dashboard">Go to Dashboard</Link>}
          </div>
        </div>
      </section>

      <section className="container" style={{ paddingBottom: 60 }}>
        <div className="grid grid-4">
          {[
            { icon: GraduationCap, v: "1,240+", l: "Students placed" },
            { icon: Building2, v: "180+", l: "Recruiting companies" },
            { icon: TrendingUp, v: "₹18 LPA", l: "Average package" },
            { icon: Trophy, v: "₹56 LPA", l: "Highest package" },
          ].map((s, i) => (
            <div key={i} className="card card-pad fade-up" style={{ animationDelay: `${i * 60}ms` }} data-testid={`stat-${i}`}>
              <s.icon size={22} color="hsl(var(--primary))"/>
              <div className="mt-2" style={{ fontSize: 28, fontWeight: 800 }}>{s.v}</div>
              <div className="text-muted">{s.l}</div>
            </div>
          ))}
        </div>

        <div className="grid grid-3 mt-6">
          {[
            { t: "Smart Skill Match", d: "Every job shows an at-a-glance match score against your skill profile." },
            { t: "Profile Completion Meter", d: "See exactly what to add to become interview-ready." },
            { t: "One Place. All Applications.", d: "Track status from Applied ➜ Shortlisted ➜ Selected in real time." },
          ].map((f, i) => (
            <div key={i} className="card card-pad fade-up" data-testid={`feature-${i}`}>
              <div className="h2">{f.t}</div>
              <p className="text-muted mt-2">{f.d}</p>
            </div>
          ))}
        </div>
      </section>

      <footer style={{ padding: "40px 0", borderTop: "1px solid hsl(var(--border))" }}>
        <div className="container flex between" style={{ flexWrap: "wrap", gap: 12 }}>
          <div className="text-muted" style={{ fontSize: 13 }}>© {new Date().getFullYear()} Campus Placement Portal</div>
          <div className="text-muted" style={{ fontSize: 13 }}>Contact: placements@campus.edu · +91 000 000 0000</div>
        </div>
      </footer>
    </>
  );
}

function AuthShell({ title, subtitle, children, testid }) {
  return (
    <div className="container" style={{ paddingTop: 60, paddingBottom: 60 }}>
      <div style={{ maxWidth: 460, margin: "0 auto" }} className="card card-pad fade-up" data-testid={testid}>
        <div className="h1 mb-1">{title}</div>
        <div className="text-muted mb-3">{subtitle}</div>
        {children}
      </div>
    </div>
  );
}

export function Login() {
  const { login, user } = useAuth();
  const [email, setEmail] = useState(""); const [password, setPassword] = useState("");
  const [err, setErr] = useState(""); const [busy, setBusy] = useState(false);
  if (user) return <Navigate to={user.role === "ADMIN" ? "/admin" : "/student"} replace/>;
  const submit = async (e) => {
    e.preventDefault(); setErr(""); setBusy(true);
    try { await login(email, password); } catch (ex) { setErr(errMsg(ex)); } finally { setBusy(false); }
  };
  return (
    <AuthShell title="Welcome back" subtitle="Sign in with your campus email." testid="login-card">
      <form onSubmit={submit} className="grid" style={{ gap: 14 }}>
        <div className="field"><label>Email</label>
          <input className="input" type="email" required value={email} onChange={e => setEmail(e.target.value)} data-testid="login-email"/></div>
        <div className="field"><label>Password</label>
          <input className="input" type="password" required value={password} onChange={e => setPassword(e.target.value)} data-testid="login-password"/></div>
        {err && <div className="badge badge-danger" data-testid="login-error">{err}</div>}
        <button className="btn btn-primary w-full" disabled={busy} data-testid="login-submit">{busy ? "Signing in..." : "Sign In"}</button>
        <div className="flex between text-muted" style={{ fontSize: 13 }}>
          <Link to="/forgot-password" data-testid="link-forgot">Forgot password?</Link>
          <Link to="/register" data-testid="link-register">Create account</Link>
        </div>
      </form>
    </AuthShell>
  );
}

export function Register() {
  const { register, user } = useAuth();
  const [f, setF] = useState({ fullName: "", email: "", password: "", rollNumber: "", mobile: "",
    branch: "CSE", department: "Engineering", year: 2026, cgpa: 8.0 });
  const [err, setErr] = useState(""); const [busy, setBusy] = useState(false);
  if (user) return <Navigate to="/student" replace/>;
  const set = (k) => (e) => setF({ ...f, [k]: e.target.value });
  const submit = async (e) => {
    e.preventDefault(); setErr(""); setBusy(true);
    try { await register({ ...f, year: Number(f.year), cgpa: Number(f.cgpa) }); }
    catch (ex) { setErr(errMsg(ex)); } finally { setBusy(false); }
  };
  return (
    <AuthShell title="Create your student account" subtitle="Fill in the essentials — you can refine your profile later." testid="register-card">
      <form onSubmit={submit} className="grid grid-2" style={{ gap: 14 }}>
        <div className="field"><label>Full Name</label><input required className="input" value={f.fullName} onChange={set("fullName")} data-testid="reg-fullName"/></div>
        <div className="field"><label>Roll Number</label><input required className="input" value={f.rollNumber} onChange={set("rollNumber")} data-testid="reg-roll"/></div>
        <div className="field"><label>Email</label><input required type="email" className="input" value={f.email} onChange={set("email")} data-testid="reg-email"/></div>
        <div className="field"><label>Mobile</label><input className="input" value={f.mobile} onChange={set("mobile")} data-testid="reg-mobile"/></div>
        <div className="field"><label>Branch</label><input className="input" value={f.branch} onChange={set("branch")} data-testid="reg-branch"/></div>
        <div className="field"><label>Department</label><input className="input" value={f.department} onChange={set("department")} data-testid="reg-department"/></div>
        <div className="field"><label>Graduation Year</label><input type="number" className="input" value={f.year} onChange={set("year")} data-testid="reg-year"/></div>
        <div className="field"><label>CGPA (0-10)</label><input type="number" step="0.01" min="0" max="10" className="input" value={f.cgpa} onChange={set("cgpa")} data-testid="reg-cgpa"/></div>
        <div className="field" style={{ gridColumn: "1/-1" }}><label>Password</label><input required type="password" className="input" value={f.password} onChange={set("password")} data-testid="reg-password"/></div>
        {err && <div className="badge badge-danger" style={{ gridColumn: "1/-1" }} data-testid="reg-error">{err}</div>}
        <button className="btn btn-primary w-full" style={{ gridColumn: "1/-1" }} disabled={busy} data-testid="reg-submit">{busy ? "Creating..." : "Create account"}</button>
        <div className="text-muted text-center" style={{ gridColumn: "1/-1", fontSize: 13 }}>
          Already have an account? <Link to="/login">Sign in</Link>
        </div>
      </form>
    </AuthShell>
  );
}

export function ForgotPassword() {
  const [f, setF] = useState({ email: "", newPassword: "" });
  const [msg, setMsg] = useState(""); const [err, setErr] = useState(""); const [busy, setBusy] = useState(false);
  const submit = async (e) => {
    e.preventDefault(); setErr(""); setMsg(""); setBusy(true);
    try { const api = (await import("../lib/api")).default;
      const { data } = await api.post("/auth/reset-password", f);
      setMsg(data.message || "Password reset");
    } catch (ex) { setErr(errMsg(ex)); } finally { setBusy(false); }
  };
  return (
    <AuthShell title="Reset password" subtitle="MVP mode: set a new password directly using your email." testid="forgot-card">
      <form onSubmit={submit} className="grid" style={{ gap: 14 }}>
        <div className="field"><label>Email</label><input type="email" required className="input" value={f.email} onChange={e => setF({ ...f, email: e.target.value })} data-testid="forgot-email"/></div>
        <div className="field"><label>New Password</label><input type="password" required className="input" value={f.newPassword} onChange={e => setF({ ...f, newPassword: e.target.value })} data-testid="forgot-newPassword"/></div>
        {err && <div className="badge badge-danger" data-testid="forgot-error">{err}</div>}
        {msg && <div className="badge badge-success" data-testid="forgot-success">{msg}</div>}
        <button className="btn btn-primary w-full" disabled={busy} data-testid="forgot-submit">{busy ? "Resetting..." : "Reset Password"}</button>
        <Link to="/login" className="text-center text-muted" style={{ fontSize: 13 }}>Back to sign in</Link>
      </form>
    </AuthShell>
  );
}
