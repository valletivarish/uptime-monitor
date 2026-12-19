import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { api, saveSession } from '../api.js';

export default function Register() {
  const navigate = useNavigate();
  const [form, setForm] = useState({ teamName: '', email: '', password: '' });
  const [error, setError] = useState(null);
  const [submitting, setSubmitting] = useState(false);

  function update(field) {
    return (e) => setForm({ ...form, [field]: e.target.value });
  }

  async function handleSubmit(event) {
    event.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      saveSession(await api('/api/auth/register', { method: 'POST', body: form }));
      navigate('/');
    } catch (err) {
      setError(err.message);
      setSubmitting(false);
    }
  }

  return (
    <div className="auth-page">
      <form className="card auth-card" onSubmit={handleSubmit}>
        <h1>Create a team</h1>
        {error && <p className="error">{error}</p>}
        <label>
          Team name
          <input value={form.teamName} onChange={update('teamName')} required autoFocus />
        </label>
        <label>
          Email
          <input type="email" value={form.email} onChange={update('email')} required />
        </label>
        <label>
          Password
          <input type="password" value={form.password} onChange={update('password')} minLength={8} required />
          <span className="hint">At least 8 characters</span>
        </label>
        <button className="btn btn-primary" disabled={submitting}>
          {submitting ? 'Creating...' : 'Create team'}
        </button>
        <p className="muted">
          Already have an account? <Link to="/login">Log in</Link>
        </p>
      </form>
    </div>
  );
}
