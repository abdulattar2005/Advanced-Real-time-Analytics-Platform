export default function AlertsPanel({ alerts }) {
  return (
    <div className="card">
      <h2>Alerts</h2>
      {alerts.length === 0 && <p className="muted">No alerts yet</p>}
      <ul className="alerts">
        {alerts.slice(0, 12).map((a) => (
          <li key={a.id} className={a.severity}>
            <span className="badge">{a.severity}</span>
            <span>{a.message}</span>
            <span className="muted small">{new Date(a.timestamp).toLocaleTimeString()}</span>
          </li>
        ))}
      </ul>
    </div>
  );
}
