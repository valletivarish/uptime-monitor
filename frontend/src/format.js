export function formatPercent(value) {
  return value == null ? '-' : `${value.toFixed(value === 100 ? 0 : 2)}%`;
}

export function formatMs(value) {
  return value == null ? '-' : `${Math.round(value)} ms`;
}

export function formatTime(iso) {
  return iso ? new Date(iso).toLocaleString() : '-';
}

export function timeAgo(iso) {
  if (!iso) return 'never';
  const seconds = Math.round((Date.now() - new Date(iso).getTime()) / 1000);
  if (seconds < 60) return `${Math.max(seconds, 0)}s ago`;
  if (seconds < 3600) return `${Math.floor(seconds / 60)}m ago`;
  if (seconds < 86400) return `${Math.floor(seconds / 3600)}h ago`;
  return `${Math.floor(seconds / 86400)}d ago`;
}

export function formatDuration(fromIso, toIso) {
  const ms = (toIso ? new Date(toIso) : new Date()) - new Date(fromIso);
  const minutes = Math.round(ms / 60000);
  if (minutes < 60) return `${minutes} min`;
  const hours = Math.floor(minutes / 60);
  return `${hours} h ${minutes % 60} min`;
}
