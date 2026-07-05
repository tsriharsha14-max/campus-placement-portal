import axios from "axios";

const BACKEND_URL = process.env.REACT_APP_BACKEND_URL || "";
export const API = `${BACKEND_URL}/api`;
export const FILES = BACKEND_URL; // uploads served under {BACKEND}/uploads/...

const client = axios.create({ baseURL: API });

client.interceptors.request.use((cfg) => {
  const token = localStorage.getItem("cpp_token");
  if (token) cfg.headers.Authorization = `Bearer ${token}`;
  return cfg;
});

client.interceptors.response.use(
  (r) => r,
  (e) => {
    if (e?.response?.status === 401) {
      localStorage.removeItem("cpp_token");
      localStorage.removeItem("cpp_user");
    }
    return Promise.reject(e);
  }
);

export function errMsg(e) {
  const d = e?.response?.data;
  if (!d) return e.message || "Something went wrong";
  if (typeof d === "string") return d;
  if (typeof d.message === "string") return d.message;
  if (typeof d.detail === "string") return d.detail;
  if (d.fieldErrors) {
    return Object.entries(d.fieldErrors).map(([k, v]) => `${k}: ${v}`).join(", ");
  }
  return JSON.stringify(d);
}

export default client;
