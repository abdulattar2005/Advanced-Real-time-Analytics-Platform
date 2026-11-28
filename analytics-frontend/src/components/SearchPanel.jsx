import { useEffect, useState } from "react";
import { searchMetrics, suggest } from "../api.js";

export default function SearchPanel({ token }) {
  const [query, setQuery] = useState("");
  const [source, setSource] = useState("");
  const [results, setResults] = useState(null);
  const [suggestions, setSuggestions] = useState([]);
  const [error, setError] = useState("");

  // autocomplete, debounced
  useEffect(() => {
    if (query.trim().length < 2) return setSuggestions([]);
    const id = setTimeout(() => suggest(token, query).then(setSuggestions).catch(() => {}), 250);
    return () => clearTimeout(id);
  }, [query, token]);

  async function run(e) {
    e?.preventDefault();
    setError("");
    try {
      setResults(await searchMetrics(token, query, 0, source));
    } catch (err) {
      setError(err.message);
    }
  }

  return (
    <div className="card">
      <h2>Search metrics</h2>
      <form className="row" onSubmit={run}>
        <input list="suggestions" placeholder="e.g. cpu, latency, revenue (typos are fine)" value={query} onChange={(e) => setQuery(e.target.value)} />
        <datalist id="suggestions">{suggestions.map((s) => <option key={s} value={s} />)}</datalist>
        <select value={source} onChange={(e) => setSource(e.target.value)}>
          <option value="">All sources</option>
          {["SIMULATED", "SQL", "NOSQL", "EXTERNAL_API", "IOT", "PIPELINE"].map((s) => <option key={s}>{s}</option>)}
        </select>
        <button>Search</button>
      </form>
      {error && <p className="error">{error}</p>}
      {results && (
        <>
          <p className="muted small">{results.totalHits} results</p>
          <table>
            <thead><tr><th>Metric</th><th>Value</th><th>Source</th><th>Time</th></tr></thead>
            <tbody>
              {results.results.map((m) => (
                <tr key={m.id}>
                  <td>{m.name}</td><td>{m.value} {m.unit}</td><td>{m.source}</td>
                  <td>{new Date(m.timestamp).toLocaleTimeString()}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </>
      )}
    </div>
  );
}
