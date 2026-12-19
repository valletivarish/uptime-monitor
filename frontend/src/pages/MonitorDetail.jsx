import { useCallback, useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { api, subscribeToMonitorUpdates } from '../api.js';
import { formatDuration, formatMs, formatPercent, formatTime, timeAgo } from '../format.js';
import StatusDot from '../components/StatusDot.jsx';
import ResponseChart from '../components/ResponseChart.jsx';

export default function MonitorDetail() {
  const { id } = useParams();
  const [monitor, setMonitor] = useState(null);
  const [stats, setStats] = useState(null);
  const [checks, setChecks] = useState([]);
  const [incidents, setIncidents] = useState([]);
  const [error, setError] = useState(null);

  const load = useCallback(() => {
    Promise.all([
      api(`/api/monitors/${id}`),
      api(`/api/monitors/${id}/stats`),
      api(`/api/monitors/${id}/checks?limit=100`),
      api(`/api/monitors/${id}/incidents`),
    ])
      .then(([m, s, c, i]) => {
        setMonitor(m);
        setStats(s);
        setChecks(c);
        setIncidents(i);
      })
      .catch((err) => setError(err.message));
  }, [id]);

  useEffect(() => {
    load();
    return subscribeToMonitorUpdates((updated) => {
      if (String(updated.id) === id) load();
    });
  }, [id, load]);

  if (error) return <p className="error">{error}</p>;
  if (!monitor) return <p className="muted">Loading...</p>;

  // The API returns newest first; the chart reads left to right in time.
  const chronological = [...checks].reverse();

  return (
    <>
      <div className="page-header">
        <div>
          <p className="muted small"><Link to="/">Monitors</Link> /</p>
          <h1>{monitor.name}</h1>
          <p className="muted">
            {monitor.method} <a href={monitor.url} target="_blank" rel="noreferrer">{monitor.url}</a>
            {' '}every {monitor.intervalSeconds}s, expects {monitor.expectedStatus}
          </p>
        </div>
        <Link to={`/monitors/${id}/edit`} className="btn">Edit</Link>
      </div>

      <div className="stat-grid">
        <div className="card stat">
          <span className="stat-label">Status</span>
          <span className="stat-value"><StatusDot status={monitor.status} paused={monitor.paused} /></span>
          <span className="muted small">Checked {timeAgo(monitor.lastCheckedAt)}</span>
        </div>
        <div className="card stat">
          <span className="stat-label">Uptime 24h</span>
          <span className="stat-value">{formatPercent(stats.uptime24h)}</span>
        </div>
        <div className="card stat">
          <span className="stat-label">Uptime 7d</span>
          <span className="stat-value">{formatPercent(stats.uptime7d)}</span>
        </div>
        <div className="card stat">
          <span className="stat-label">Avg response 24h</span>
          <span className="stat-value">{formatMs(stats.avgResponseMs24h)}</span>
        </div>
      </div>

      <section className="card section">
        <h2>Response time</h2>
        <ResponseChart checks={chronological} />
      </section>

      <section className="card section">
        <h2>Incidents</h2>
        {incidents.length === 0 ? (
          <p className="muted">No incidents recorded.</p>
        ) : (
          <table>
            <thead>
              <tr><th>Started</th><th>Duration</th><th>Cause</th><th>State</th></tr>
            </thead>
            <tbody>
              {incidents.map((i) => (
                <tr key={i.id}>
                  <td>{formatTime(i.startedAt)}</td>
                  <td>{formatDuration(i.startedAt, i.resolvedAt)}</td>
                  <td>{i.cause}</td>
                  <td>{i.resolvedAt ? <span className="muted">Resolved</span> : <span className="text-down">Ongoing</span>}</td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </section>

      <section className="card section">
        <h2>Recent checks</h2>
        {checks.length === 0 ? (
          <p className="muted">No checks yet. The first one runs within a few seconds of saving.</p>
        ) : (
          <table>
            <thead>
              <tr><th>Time</th><th>Result</th><th className="num">Status code</th><th className="num">Response</th><th>Error</th></tr>
            </thead>
            <tbody>
              {checks.slice(0, 20).map((c) => (
                <tr key={c.id}>
                  <td>{formatTime(c.checkedAt)}</td>
                  <td>{c.ok ? <span className="text-up">OK</span> : <span className="text-down">Failed</span>}</td>
                  <td className="num">{c.statusCode ?? '-'}</td>
                  <td className="num">{formatMs(c.responseMs)}</td>
                  <td className="muted">{c.error}</td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </section>
    </>
  );
}
