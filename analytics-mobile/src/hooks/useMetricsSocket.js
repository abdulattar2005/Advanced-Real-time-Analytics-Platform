import { useEffect, useRef, useState } from "react";
import { WS_URL } from "../config";
import { loadSnapshot, saveSnapshot } from "../cache";
import { addPoint, backoffDelay } from "../series";

/** Live metrics over WebSocket with automatic reconnect and an offline cache fallback. */
export function useMetricsSocket(token, names) {
  const [series, setSeries] = useState({});
  const [status, setStatus] = useState("connecting");
  const [cachedAt, setCachedAt] = useState(null);
  const latestSeries = useRef({});

  useEffect(() => {
    let ws;
    let attempt = 0;
    let timer;
    let stopped = false;
    const buffer = [];

    loadSnapshot().then((snap) => {
      if (snap && Object.keys(latestSeries.current).length === 0) {
        setSeries(snap.series);
        setCachedAt(snap.savedAt);
      }
    });

    const connect = () => {
      ws = new WebSocket(`${WS_URL}/ws/metrics?token=${encodeURIComponent(token)}&names=${names.join(",")}`);
      ws.onopen = () => { attempt = 0; setStatus("live"); setCachedAt(null); };
      ws.onmessage = (e) => { try { buffer.push(JSON.parse(e.data)); } catch {} };
      ws.onclose = () => {
        if (stopped) return;
        setStatus("offline");
        timer = setTimeout(connect, backoffDelay(attempt++));
      };
      ws.onerror = () => ws.close();
    };
    connect();

    const flush = setInterval(() => {
      if (buffer.length === 0) return;
      const batch = buffer.splice(0, buffer.length);
      setSeries((prev) => {
        const next = batch.reduce((acc, m) => addPoint(acc, m), prev);
        latestSeries.current = next;
        return next;
      });
    }, 1000);

    const persist = setInterval(() => {
      if (Object.keys(latestSeries.current).length) saveSnapshot(latestSeries.current).catch(() => {});
    }, 10000);

    return () => { stopped = true; clearTimeout(timer); clearInterval(flush); clearInterval(persist); ws && ws.close(); };
  }, [token]);

  return { series, status, cachedAt };
}
