import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api, subscribeToMonitorUpdates, toMonitorRequest } from '../api.js';
import { formatMs, formatPercent, timeAgo } from '../format.js';
import StatusDot from '../components/StatusDot.jsx';

export default function Dashboard() {
  const [monitors, setMonitors] = useState(null);
  const [uptime, setUptime] = useState({});
  const [error, setError] = useState(null);

  function loadUptime(id) {
    api(`/api/monitors/${id}/stats`)
      .then((stats) => setUptime((prev) => ({ ...prev, [id]: stats.uptime24h })))
      .catch(() => {});
  }

  useEffect(() => {
    api('/api/monitors')
      .then((list) => {
        setMonitors(list);
        list.forEach((m) => loadUptime(m.id));
      })
      .catch((err) => setError(err.message));

    return subscribeToMonitorUpdates((updated) => {
      setMonitors((prev) => prev && prev.map((m) => (m.id === updated.id ? updated : m)));
      loadUptime(updated.id);
    });
  }, []);

  async function togglePaused(monitor) {
    try {
      const saved = await api(`/api/monitors/${monitor.id}`, {
        method: 'PUT',
        body: { ...toMonitorRequest(monitor), paused: !monitor.paused },
      });
      setMonitors(monitors.map((m) => (m.id === saved.id ? saved : m)));
    } catch (err) {
      setError(err.message);
    }
  }

  async function remove(monitor) {
    if (!window.confirm(`Delete "${monitor.name}" and all its check history?`)) return;
    try {
      await api(`/api/monitors/${monitor.id}`, { method: 'DELETE' });
      setMonitors(monitors.filter((m) => m.id !== monitor.id));
    } catch (err) {
      setError(err.message);
    }
  }

  const downCount = monitors ? monitors.filter((m) => !m.paused && m.status === 'DOWN').length : 0;

  return (
    <>
      <div className="page-header">
        <div>
          <h1>Monitors</h1>
          {monitors && monitors.length > 0 && (
            <p className="muted">
              {monitors.length} monitor{monitors.length === 1 ? '' : 's'}
              {downCount > 0 ? `, ${downCount} down` : ', all up'}
            </p>
          )}
        </div>
        <Link to="/monitors/new" className="btn btn-primary">Add monitor</Link>
      </div>

      {error && <p className="error">{error}</p>}
      {monitors === null && !error && <p className="muted">Loading...</p>}

      {monitors && monitors.length === 0 && (
        <div className="card empty">
          <p>No monitors yet. Add a URL and it will be checked on the interval you choose.</p>
          <Link to="/monitors/new" className="btn btn-primary">Add your first monitor</Link>
        </div>
      )}

      {monitors && monitors.length > 0 && (
        <div className="card table-card">
          <table>
            <thead>
              <tr>
                <th>Status</th>
                <th>Name</th>
                <th className="num">Response</th>
                <th className="num">Uptime 24h</th>
                <th>Last check</th>
                <th />
              </tr>
            </thead>
            <tbody>
              {monitors.map((m) => (
                <tr key={m.id}>
                  <td><StatusDot status={m.status} paused={m.paused} /></td>
                  <td>
                    <Link to={`/monitors/${m.id}`} className="monitor-name">{m.name}</Link>
                    <div className="muted small truncate">{m.url}</div>
                  </td>
                  <td className="num">{formatMs(m.lastResponseMs)}</td>
                  <td className="num">{formatPercent(uptime[m.id])}</td>
                  <td className="muted">{timeAgo(m.lastCheckedAt)}</td>
                  <td className="actions">
                    <button className="btn btn-small" onClick={() => togglePaused(m)}>
                      {m.paused ? 'Resume' : 'Pause'}
                    </button>
                    <Link to={`/monitors/${m.id}/edit`} className="btn btn-small">Edit</Link>
                    <button className="btn btn-small btn-danger" onClick={() => remove(m)}>Delete</button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </>
  );
}
