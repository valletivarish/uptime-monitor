import { Link, Navigate, Outlet, Route, Routes, useNavigate } from 'react-router-dom';
import { clearSession, getTeam, getToken } from './api.js';
import Login from './pages/Login.jsx';
import Register from './pages/Register.jsx';
import Dashboard from './pages/Dashboard.jsx';
import MonitorForm from './pages/MonitorForm.jsx';
import MonitorDetail from './pages/MonitorDetail.jsx';
import StatusPage from './pages/StatusPage.jsx';

function AppLayout() {
  const navigate = useNavigate();
  const team = getTeam();

  if (!getToken()) {
    return <Navigate to="/login" replace />;
  }

  function logout() {
    clearSession();
    navigate('/login');
  }

  return (
    <>
      <header className="topbar">
        <div className="topbar-inner">
          <Link to="/" className="brand">Uptime</Link>
          <nav className="topbar-nav">
            <Link to="/">Monitors</Link>
            {team.slug && (
              <a href={`/status/${team.slug}`} target="_blank" rel="noreferrer">Status page</a>
            )}
          </nav>
          <div className="topbar-right">
            <span className="muted">{team.name}</span>
            <button className="btn btn-small" onClick={logout}>Log out</button>
          </div>
        </div>
      </header>
      <main className="container">
        <Outlet />
      </main>
    </>
  );
}

export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<Login />} />
      <Route path="/register" element={<Register />} />
      <Route path="/status/:slug" element={<StatusPage />} />
      <Route element={<AppLayout />}>
        <Route path="/" element={<Dashboard />} />
        <Route path="/monitors/new" element={<MonitorForm />} />
        <Route path="/monitors/:id" element={<MonitorDetail />} />
        <Route path="/monitors/:id/edit" element={<MonitorForm />} />
      </Route>
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
