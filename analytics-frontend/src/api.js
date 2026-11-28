const BASE = import.meta.env.VITE_API_URL ?? "";

export async function login(username, password) {
  const res = await fetch(`${BASE}/api/auth/login`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ username, password }),
  });
  if (!res.ok) throw new Error(res.status === 401 ? "Wrong username or password" : "Login failed");
  return res.json();
}

async function authed(path, token, options = {}) {
  const res = await fetch(`${BASE}${path}`, {
    ...options,
    headers: { Authorization: `Bearer ${token}`, "Content-Type": "application/json", ...(options.headers || {}) },
  });
  if (res.status === 401) throw new Error("SESSION_EXPIRED");
  if (res.status === 403) throw new Error("You do not have permission for this action");
  if (!res.ok) {
    const body = await res.json().catch(() => ({}));
    throw new Error(body.message || body.detail || `Request failed (${res.status})`);
  }
  return res.json();
}

export const getLatest = (token) => authed("/api/analytics/metrics/latest", token);
export const getHistory = (token, name, minutes = 15) =>
  authed(`/api/analytics/metrics/history?name=${encodeURIComponent(name)}&minutes=${minutes}`, token);
export const getSummary = (token, name, minutes = 15) =>
  authed(`/api/analytics/summary?name=${encodeURIComponent(name)}&minutes=${minutes}`, token);
export const searchMetrics = (token, query, page = 0, source = "") =>
  authed(`/api/analytics/search?query=${encodeURIComponent(query)}&page=${page}${source ? `&source=${source}` : ""}`, token);
export const suggest = (token, prefix) =>
  authed(`/api/analytics/search/suggest?prefix=${encodeURIComponent(prefix)}`, token);
export const predict = (token, metricName, horizon = 30) =>
  authed("/api/analytics/predict", token, { method: "POST", body: JSON.stringify({ metricName, horizon }) });
export const getAlerts = (token) => authed("/api/alerts", token);

/** EventSource cannot send headers, so the backend also accepts ?token= on /stream endpoints. */
export const streamUrl = (path, token) => `${BASE}${path}?token=${encodeURIComponent(token)}`;
