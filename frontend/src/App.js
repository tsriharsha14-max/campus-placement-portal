import "./App.css";
import { BrowserRouter, Routes, Route, Navigate, Outlet } from "react-router-dom";
import { AuthProvider, useAuth } from "./lib/auth";
import { TopBar, Sidebar } from "./lib/Nav";
import { Landing, Login, Register, ForgotPassword } from "./pages/Public";
import { StudentDashboard, StudentProfile, StudentJobs, StudentApplications } from "./pages/Student";
import { AdminDashboard, AdminJobs, AdminStudents } from "./pages/Admin";

function RequireRole({ role }) {
  const { user } = useAuth();
  if (!user) return <Navigate to="/login" replace/>;
  if (user.role !== role) return <Navigate to="/" replace/>;
  return (
    <div className="app-shell">
      <Sidebar role={role}/>
      <div className="main"><Outlet/></div>
    </div>
  );
}

function App() {
  return (
    <AuthProvider>
      <BrowserRouter>
        <TopBar/>
        <Routes>
          <Route path="/" element={<Landing/>}/>
          <Route path="/login" element={<Login/>}/>
          <Route path="/register" element={<Register/>}/>
          <Route path="/forgot-password" element={<ForgotPassword/>}/>

          <Route element={<RequireRole role="STUDENT"/>}>
            <Route path="/student" element={<StudentDashboard/>}/>
            <Route path="/student/profile" element={<StudentProfile/>}/>
            <Route path="/student/jobs" element={<StudentJobs/>}/>
            <Route path="/student/applications" element={<StudentApplications/>}/>
          </Route>

          <Route element={<RequireRole role="ADMIN"/>}>
            <Route path="/admin" element={<AdminDashboard/>}/>
            <Route path="/admin/jobs" element={<AdminJobs/>}/>
            <Route path="/admin/students" element={<AdminStudents/>}/>
          </Route>

          <Route path="*" element={
            <div className="container" style={{ paddingTop: 80, textAlign: "center" }}>
              <div className="h1">404</div>
              <div className="text-muted">Page not found.</div>
            </div>
          }/>
        </Routes>
      </BrowserRouter>
    </AuthProvider>
  );
}

export default App;
