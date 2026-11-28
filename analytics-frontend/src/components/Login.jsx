import { useState } from "react";
import { login } from "../api.js";

export default function Login({ onLogin }) {
  const [username, setUsername] = useState("analyst");
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  async function submit(e) {
    e.preventDefault();
    setBusy(true);
    setError("");
    try {
      const data = await login(username, password);
      onLogin({ token: data.token, username, roles: data.roles });
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  }

  return (
    <div className="login">
      <form className="card" onSubmit={submit}>
        <h1>Analytics Dashboard</h1>
        <p className="muted">Sign in to see live metrics</p>
        <label>Username<input value={username} onChange={(e) => setUsername(e.target.value)} autoFocus /></label>
        <label>Password<input type="password" value={password} onChange={(e) => setPassword(e.target.value)} /></label>
        {error && <p className="error">{error}</p>}
        <button disabled={busy || !password}>{busy ? "Signing in..." : "Sign in"}</button>
        <p className="muted small">Demo users: admin, analyst, viewer (see backend application.yml)</p>
      </form>
    </div>
  );
}
