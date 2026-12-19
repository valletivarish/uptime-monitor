const BASE_URL = import.meta.env.VITE_API_URL || 'http://localhost:8080';

export function getToken() {
  return localStorage.getItem('token');
}

export function getTeam() {
  return { name: localStorage.getItem('teamName'), slug: localStorage.getItem('teamSlug') };
}

export function saveSession({ token, teamName, teamSlug }) {
  localStorage.setItem('token', token);
  localStorage.setItem('teamName', teamName);
  localStorage.setItem('teamSlug', teamSlug);
}

export function clearSession() {
  localStorage.removeItem('token');
  localStorage.removeItem('teamName');
  localStorage.removeItem('teamSlug');
}

// The backend answers errors with RFC 7807 problem details; turn those into a readable message.
function messageFrom(problem, status) {
  if (!problem) return `Request failed (${status})`;
  if (problem.errors) {
    const fields = Object.entries(problem.errors).map(([field, msg]) => `${field} ${msg}`);
    return fields.join(', ');
  }
  return problem.detail || problem.title || `Request failed (${status})`;
}

export async function api(path, { method = 'GET', body } = {}) {
  const token = getToken();
  const headers = {};
  if (body !== undefined) headers['Content-Type'] = 'application/json';
  if (token) headers.Authorization = `Bearer ${token}`;

  const res = await fetch(BASE_URL + path, {
    method,
    headers,
    body: body !== undefined ? JSON.stringify(body) : undefined,
  });

  if (res.status === 401 && token) {
    // Token expired or invalid: start over at the login page.
    clearSession();
    window.location.assign('/login');
    return new Promise(() => {});
  }
  if (!res.ok) {
    const problem = await res.json().catch(() => null);
    throw new Error(messageFrom(problem, res.status));
  }
  return res.status === 204 ? null : res.json();
}

// EventSource can't send an Authorization header, so the token goes in the query string.
// Calls onUpdate(monitor) after every check of one of the team's monitors. Returns a cleanup function.
export function subscribeToMonitorUpdates(onUpdate) {
  const source = new EventSource(`${BASE_URL}/api/stream?token=${encodeURIComponent(getToken())}`);
  source.addEventListener('monitor-updated', (event) => onUpdate(JSON.parse(event.data)));
  return () => source.close();
}

// The fields the create/update endpoints accept, taken from a monitor returned by the API.
export function toMonitorRequest(monitor) {
  const { name, url, method, intervalSeconds, timeoutMs, expectedStatus, alertWebhookUrl, alertEmail, paused } = monitor;
  return { name, url, method, intervalSeconds, timeoutMs, expectedStatus, alertWebhookUrl, alertEmail, paused };
}
