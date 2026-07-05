import { createContext, useContext, useEffect, useState } from "react";
import api from "./api";

const AuthCtx = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => {
    try { return JSON.parse(localStorage.getItem("cpp_user") || "null"); }
    catch { return null; }
  });
  const [theme, setTheme] = useState(() => localStorage.getItem("cpp_theme") || "light");

  useEffect(() => {
    document.documentElement.classList.toggle("dark", theme === "dark");
    localStorage.setItem("cpp_theme", theme);
  }, [theme]);

  const saveSession = (data) => {
    localStorage.setItem("cpp_token", data.token);
    const u = { userId: data.userId, fullName: data.fullName, email: data.email,
                role: data.role, studentId: data.studentId };
    localStorage.setItem("cpp_user", JSON.stringify(u));
    setUser(u);
  };

  const login = async (email, password) => {
    const { data } = await api.post("/auth/login", { email, password });
    saveSession(data);
    return data;
  };

  const register = async (payload) => {
    const { data } = await api.post("/auth/register", payload);
    saveSession(data);
    return data;
  };

  const logout = () => {
    localStorage.removeItem("cpp_token");
    localStorage.removeItem("cpp_user");
    setUser(null);
  };

  const toggleTheme = () => setTheme((t) => (t === "dark" ? "light" : "dark"));

  return (
    <AuthCtx.Provider value={{ user, login, register, logout, theme, toggleTheme }}>
      {children}
    </AuthCtx.Provider>
  );
}

export const useAuth = () => useContext(AuthCtx);
