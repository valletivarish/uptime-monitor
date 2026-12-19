import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { api, toMonitorRequest } from '../api.js';

const EMPTY = {
  name: '',
  url: 'https://',
  method: 'GET',
  intervalSeconds: 60,
  timeoutMs: 10000,
  expectedStatus: 200,
  alertWebhookUrl: '',
  alertEmail: '',
  paused: false,
};

export default function MonitorForm() {
  const { id } = useParams();
  const navigate = useNavigate();
  const [form, setForm] = useState(id ? null : EMPTY);
  const [error, setError] = useState(null);
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    if (!id) return;
    api(`/api/monitors/${id}`)
      .then((m) => {
        const request = toMonitorRequest(m);
        setForm({ ...request, alertWebhookUrl: request.alertWebhookUrl ?? '', alertEmail: request.alertEmail ?? '' });
      })
      .catch((err) => setError(err.message));
  }, [id]);

  function update(field, asNumber = false) {
    return (e) => setForm({ ...form, [field]: asNumber ? Number(e.target.value) : e.target.value });
  }

  async function handleSubmit(event) {
    event.preventDefault();
    setError(null);
    setSaving(true);
    try {
      const saved = await api(id ? `/api/monitors/${id}` : '/api/monitors', {
        method: id ? 'PUT' : 'POST',
        body: form,
      });
      navigate(`/monitors/${saved.id}`);
    } catch (err) {
      setError(err.message);
      setSaving(false);
    }
  }

  if (!form) {
    return error ? <p className="error">{error}</p> : <p className="muted">Loading...</p>;
  }

  return (
    <>
      <div className="page-header">
        <h1>{id ? 'Edit monitor' : 'Add monitor'}</h1>
      </div>
      <form className="card form" onSubmit={handleSubmit}>
        {error && <p className="error">{error}</p>}

        <label>
          Name
          <input value={form.name} onChange={update('name')} placeholder="Marketing site" required />
        </label>
        <label>
          URL
          <input type="url" value={form.url} onChange={update('url')} required />
        </label>

        <div className="form-row">
          <label>
            Method
            <select value={form.method} onChange={update('method')}>
              <option>GET</option>
              <option>HEAD</option>
            </select>
          </label>
          <label>
            Check every (seconds)
            <input type="number" min={30} max={86400} value={form.intervalSeconds}
              onChange={update('intervalSeconds', true)} required />
          </label>
          <label>
            Timeout (ms)
            <input type="number" min={1000} max={20000} step={500} value={form.timeoutMs}
              onChange={update('timeoutMs', true)} required />
          </label>
          <label>
            Expected status
            <input type="number" min={100} max={599} value={form.expectedStatus}
              onChange={update('expectedStatus', true)} required />
          </label>
        </div>

        <h2>Alerts</h2>
        <p className="muted small">Sent when the monitor goes down and when it recovers. Both are optional.</p>
        <label>
          Webhook URL
          <input type="url" value={form.alertWebhookUrl} onChange={update('alertWebhookUrl')}
            placeholder="https://hooks.slack.com/services/..." />
          <span className="hint">Receives a POST with {'{"text": "..."}'}, the format Slack incoming webhooks expect.</span>
        </label>
        <label>
          Email
          <input type="email" value={form.alertEmail} onChange={update('alertEmail')} placeholder="oncall@example.com" />
        </label>

        <label className="checkbox">
          <input type="checkbox" checked={form.paused}
            onChange={(e) => setForm({ ...form, paused: e.target.checked })} />
          Paused
        </label>

        <div className="form-actions">
          <button className="btn btn-primary" disabled={saving}>{saving ? 'Saving...' : 'Save'}</button>
          <Link to={id ? `/monitors/${id}` : '/'} className="btn">Cancel</Link>
        </div>
      </form>
    </>
  );
}
