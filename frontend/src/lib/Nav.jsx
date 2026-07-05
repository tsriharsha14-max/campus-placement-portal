import { Link, NavLink, useNavigate } from "react-router-dom";
import { useAuth } from "./auth";
import { Moon, Sun, LogOut, LayoutDashboard, User, Briefcase, FileText, Users, ClipboardList, GraduationCap } from "lucide-react";

export function TopBar() {
  const { user, logout, theme, toggleTheme } = useAuth();
  const nav = useNavigate();
  return (
    <header className="topbar" data-testid="topbar">
      <div className="inner">
        <Link to="/" className="brand" data-testid="brand-link">
          <div className="brand-logo">CP</div>
          <div>
            <div style={{ fontSize: 16 }}>Campus Placement</div>
            <div style={{ fontSize: 11, color: "hsl(var(--muted))", fontWeight: 500 }}>Portal</div>
          </div>
        </Link>
        <div className="flex center gap-2">
          <button className="btn btn-ghost btn-sm" onClick={toggleTheme} data-testid="theme-toggle"
                  aria-label="Toggle theme">
            {theme === "dark" ? <Sun size={16}/> : <Moon size={16}/>}
            {theme === "dark" ? "Light" : "Dark"}
          </button>
          {user ? (
            <>
              <span className="badge badge-primary" data-testid="user-role">{user.role}</span>
              <span className="text-muted" style={{ fontSize: 13 }}>{user.fullName}</span>
              <button className="btn btn-ghost btn-sm" data-testid="logout-btn"
                onClick={() => { logout(); nav("/"); }}>
                <LogOut size={14}/> Logout
              </button>
            </>
          ) : (
            <>
              <Link to="/login" className="btn btn-ghost btn-sm" data-testid="nav-login">Login</Link>
              <Link to="/register" className="btn btn-primary btn-sm" data-testid="nav-register">Register</Link>
            </>
          )}
        </div>
      </div>
    </header>
  );
}

export function Sidebar({ role }) {
  const items = role === "ADMIN" ? [
    { to: "/admin", icon: LayoutDashboard, label: "Dashboard", testid: "side-admin-dashboard", end: true },
    { to: "/admin/jobs", icon: Briefcase, label: "Jobs", testid: "side-admin-jobs" },
    { to: "/admin/students", icon: Users, label: "Students", testid: "side-admin-students" },
  ] : [
    { to: "/student", icon: LayoutDashboard, label: "Dashboard", testid: "side-student-dashboard", end: true },
    { to: "/student/jobs", icon: Briefcase, label: "Browse Jobs", testid: "side-student-jobs" },
    { to: "/student/applications", icon: ClipboardList, label: "My Applications", testid: "side-student-apps" },
    { to: "/student/profile", icon: User, label: "Profile", testid: "side-student-profile" },
  ];
  return (
    <aside className="sidebar" data-testid="sidebar">
      <h4>{role === "ADMIN" ? "Placement Officer" : "Student"}</h4>
      {items.map((it) => (
        <NavLink key={it.to} to={it.to} end={it.end}
          className={({ isActive }) => (isActive ? "active" : "")}
          data-testid={it.testid}>
          <it.icon size={16}/> {it.label}
        </NavLink>
      ))}
    </aside>
  );
}
