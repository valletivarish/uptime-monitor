import { useEffect, useState } from 'react';
import { useParams } from 'react-router-dom';
import { api } from '../api.js';
import { formatPercent, formatTime } from '../format.js';
import StatusDot from '../components/StatusDot.jsx';

const REFRESH_MS = 30_000;

export default function StatusPage() {
  const { slug } = useParams();
  const [page, setPage] = useState(null);
  const [error, setError] = useState(null);

  useEffect(() => {
    function load() {
      api(`/api/public/status/${slug}`)
        .then((data) => {
          setPage(data);
          setError(null);
        })
        .catch((err) => setError(err.message));
    }
    load();
    const timer = setInterval(load, REFRESH_MS);
    return () => clearInterval(timer);
  }, [slug]);

  if (error && !page) {
    return <div className="status-page"><p className="error">{error}</p></div>;
  }
  if (!page) {
    return <div className="status-page"><p className="muted">Loading...</p></div>;
  }

  const down = page.monitors.filter((m) => m.status === 'DOWN');

  return (
    <div className="status-page">
      <h1>{page.teamName}</h1>
      <div className={`banner ${down.length ? 'banner-down' : 'banner-up'}`}>
        {down.length === 0
          ? 'All systems operational'
          : `${down.length} of ${page.monitors.length} services down`}
      </div>

      {page.openIncidents.length > 0 && (
        <section className="card section">
          <h2>Ongoing incidents</h2>
          <ul className="incident-list">
            {page.openIncidents.map((i) => (
              <li key={`${i.monitorName}-${i.startedAt}`}>
                <strong>{i.monitorName}</strong>
                <span className="muted"> since {formatTime(i.startedAt)}</span>
                {i.cause && <div className="muted small">{i.cause}</div>}
              </li>
            ))}
          </ul>
        </section>
      )}

      <section className="card table-card">
        <table>
          <thead>
            <tr><th>Service</th><th>Status</th><th className="num">Uptime 24h</th></tr>
          </thead>
          <tbody>
            {page.monitors.map((m, index) => (
              <tr key={index}>
                <td>{m.name}</td>
                <td><StatusDot status={m.status} /></td>
                <td className="num">{formatPercent(m.uptime24h)}</td>
              </tr>
            ))}
          </tbody>
        </table>
        {page.monitors.length === 0 && <p className="muted empty">No services are being monitored yet.</p>}
      </section>
      <p className="muted small footer-note">Refreshes every 30 seconds.</p>
    </div>
  );
}
