import { useState } from "react";
import { predict } from "./api.js";
import AlertsPanel from "./components/AlertsPanel.jsx";
import LiveChart from "./components/LiveChart.jsx";
import Login from "./components/Login.jsx";
import MetricCards from "./components/MetricCards.jsx";
import SearchPanel from "./components/SearchPanel.jsx";
import { useAlerts } from "./hooks/useAlerts.js";
import { useMetricStream } from "./hooks/useMetricStream.js";

function Dashboard({ session, onLogout }) {
  const { token, roles } = session;
  const { series, status } = useMetricStream(token, onLogout);
  const alerts = useAlerts(token);
  const [selected, setSelected] = useState("requests_per_second");
  const [forecast, setForecast] = useState([]);
  const [forecastInfo, setForecastInfo] = useState("");

  const canPredict = roles.includes("ADMIN") || roles.includes("ANALYST");

  async function runPrediction() {
    setForecastInfo("Calculating...");
    try {
      const result = await predict(token, selected, 30);
      setForecast(result.forecast);
      setForecastInfo(`Model: ${result.model}${result.note ? ` (${result.note})` : ""}`);
    } catch (err) {
      setForecast([]);
      setForecastInfo(err.message);
    }
  }

  return (
    <main>
      <header>
        <h1>Real-time Analytics</h1>
        <div className="row">
          <span className={`status ${status}`}>{status}</span>
          <span className="muted">{session.username} ({roles.join(", ")})</span>
          <button className="ghost" onClick={onLogout}>Sign out</button>
        </div>
      </header>

      <MetricCards series={series} selected={selected} onSelect={(n) => { setSelected(n); setForecast([]); setForecastInfo(""); }} />

      <div className="grid">
        <div>
          <LiveChart name={selected} points={series[selected]} forecast={forecast} />
          <div className="row forecast">
            {canPredict
              ? <button onClick={runPrediction}>Predict next 30 steps</button>
              : <span className="muted small">Predictions need the analyst or admin role</span>}
            <span className="muted small">{forecastInfo}</span>
          </div>
        </div>
        <AlertsPanel alerts={alerts} />
      </div>

      <SearchPanel token={token} />
    </main>
  );
}

export default function App() {
  // The token lives in memory only: a page refresh signs the user out (safer than localStorage).
  const [session, setSession] = useState(null);
  return session ? <Dashboard session={session} onLogout={() => setSession(null)} /> : <Login onLogin={setSession} />;
}
