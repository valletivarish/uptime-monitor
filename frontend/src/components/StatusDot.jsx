// paused wins over the last known status, since a paused monitor isn't being checked.
export default function StatusDot({ status, paused }) {
  const state = paused ? 'paused' : status.toLowerCase();
  const label = paused ? 'Paused' : status.charAt(0) + status.slice(1).toLowerCase();
  return (
    <span className="status">
      <span className={`dot dot-${state}`} aria-hidden="true" />
      {label}
    </span>
  );
}
