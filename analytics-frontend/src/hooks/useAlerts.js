import { useEffect, useState } from "react";
import { getAlerts, streamUrl } from "../api.js";

export function useAlerts(token) {
  const [alerts, setAlerts] = useState([]);

  useEffect(() => {
    getAlerts(token).then(setAlerts).catch(() => {});
    const source = new EventSource(streamUrl("/api/alerts/stream", token));
    source.addEventListener("alert", (e) => {
      const alert = JSON.parse(e.data);
      setAlerts((prev) => [alert, ...prev].slice(0, 50));
    });
    return () => source.close();
  }, [token]);

  return alerts;
}
