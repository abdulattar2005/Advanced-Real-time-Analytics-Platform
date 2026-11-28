import { CartesianGrid, Line, LineChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from "recharts";

const time = (iso) => new Date(iso).toLocaleTimeString([], { hour12: false });

/** Live line chart of one metric; optional forecast is drawn as a second, dashed line. */
export default function LiveChart({ name, points = [], forecast = [] }) {
  const data = [
    ...points.map((p) => ({ t: p.timestamp, value: p.value })),
    ...forecast.map((p) => ({ t: p.timestamp, forecast: p.value })),
  ];
  return (
    <div className="card">
      <h2>{name ? name.replaceAll("_", " ") : "Select a metric"}</h2>
      <ResponsiveContainer width="100%" height={300}>
        <LineChart data={data}>
          <CartesianGrid strokeDasharray="3 3" stroke="#e5e7eb" />
          <XAxis dataKey="t" tickFormatter={time} minTickGap={40} fontSize={12} />
          <YAxis domain={["auto", "auto"]} fontSize={12} width={50} />
          <Tooltip labelFormatter={time} />
          <Line type="monotone" dataKey="value" name="actual" stroke="#2563eb" dot={false} isAnimationActive={false} />
          <Line type="monotone" dataKey="forecast" name="forecast" stroke="#f97316" strokeDasharray="6 4" dot={false} isAnimationActive={false} />
        </LineChart>
      </ResponsiveContainer>
    </div>
  );
}
