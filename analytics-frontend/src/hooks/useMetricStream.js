import { useEffect, useRef, useState } from "react";
import { getLatest, streamUrl } from "../api.js";

export const MAX_POINTS = 60;

/** Keeps the latest value and a rolling window of points per metric, fed by Server-Sent Events. */
export function addPoint(series, metric, max = MAX_POINTS) {
  const list = series[metric.name] ? [...series[metric.name], metric] : [metric];
  return { ...series, [metric.name]: list.slice(-max) };
}

export function useMetricStream(token, onAuthError) {
  const [series, setSeries] = useState({});
  const [status, setStatus] = useState("connecting");
  const buffer = useRef([]);

  useEffect(() => {
    let closed = false;

    getLatest(token)
      .then((latest) => latest.forEach((m) => buffer.current.push(m)))
      .catch((e) => e.message === "SESSION_EXPIRED" && onAuthError());

    const source = new EventSource(streamUrl("/api/analytics/metrics/stream", token));
    source.onopen = () => setStatus("live");
    source.onerror = () => !closed && setStatus("reconnecting");
    source.addEventListener("metric", (e) => buffer.current.push(JSON.parse(e.data)));

    // Flush the buffer 2x per second: re-rendering for every one of ~8 events/s would waste CPU.
    const timer = setInterval(() => {
      if (buffer.current.length === 0) return;
      const batch = buffer.current;
      buffer.current = [];
      setSeries((prev) => batch.reduce((acc, m) => addPoint(acc, m), prev));
    }, 500);

    return () => {
      closed = true;
      clearInterval(timer);
      source.close();
    };
  }, [token]);

  return { series, status };
}
