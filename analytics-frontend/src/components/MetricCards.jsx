import { Line, LineChart, ResponsiveContainer } from "recharts";

const FEATURED = ["requests_per_second", "response_time_ms", "active_users", "cpu_usage", "error_rate", "conversion_rate"];

export function formatValue(m) {
  const v = Number.isInteger(m.value) ? m.value : m.value.toFixed(1);
  return `${v} ${m.unit ?? ""}`.trim();
}

export default function MetricCards({ series, selected, onSelect }) {
  const names = FEATURED.filter((n) => series[n]);
  return (
    <div className="cards">
      {names.map((name) => {
        const points = series[name];
        const last = points[points.length - 1];
        return (
          <button key={name} className={`card metric ${selected === name ? "selected" : ""}`} onClick={() => onSelect(name)}>
            <span className="muted small">{name.replaceAll("_", " ")}</span>
            <strong>{formatValue(last)}</strong>
            <ResponsiveContainer width="100%" height={36}>
              <LineChart data={points}>
                <Line type="monotone" dataKey="value" stroke="#2563eb" strokeWidth={1.5} dot={false} isAnimationActive={false} />
              </LineChart>
            </ResponsiveContainer>
          </button>
        );
      })}
    </div>
  );
}
