/** Pure helper (unit tested): append a point and keep the last `max` points per metric. */
export function addPoint(series, metric, max = 60) {
  const list = series[metric.name] ? [...series[metric.name], metric] : [metric];
  return { ...series, [metric.name]: list.slice(-max) };
}

/** Exponential back-off for WebSocket reconnects: 1s, 2s, 4s ... capped at 30s. */
export function backoffDelay(attempt) {
  return Math.min(30000, 1000 * 2 ** attempt);
}
