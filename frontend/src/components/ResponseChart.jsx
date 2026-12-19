const WIDTH = 640;
const HEIGHT = 180;
const PAD = { top: 12, right: 12, bottom: 24, left: 64 };

// Line chart of response times, oldest on the left. Failed checks are drawn as red dots.
export default function ResponseChart({ checks }) {
  const points = checks.filter((c) => c.responseMs != null);
  if (points.length < 2) {
    return <p className="muted">Not enough checks yet to draw a chart.</p>;
  }

  const maxMs = Math.max(...points.map((c) => c.responseMs));
  const top = niceCeiling(maxMs);
  const innerW = WIDTH - PAD.left - PAD.right;
  const innerH = HEIGHT - PAD.top - PAD.bottom;
  const x = (i) => PAD.left + (i / (points.length - 1)) * innerW;
  const y = (ms) => PAD.top + innerH - (ms / top) * innerH;

  const line = points.map((c, i) => `${x(i).toFixed(1)},${y(c.responseMs).toFixed(1)}`).join(' ');
  const gridLines = [0, top / 2, top];

  return (
    <svg className="chart" viewBox={`0 0 ${WIDTH} ${HEIGHT}`} role="img"
      aria-label={`Response times of the last ${points.length} checks`}>
      {gridLines.map((ms) => (
        <g key={ms}>
          <line x1={PAD.left} x2={WIDTH - PAD.right} y1={y(ms)} y2={y(ms)} className="chart-grid" />
          <text x={PAD.left - 8} y={y(ms) + 4} textAnchor="end" className="chart-label">{Math.round(ms)} ms</text>
        </g>
      ))}
      <polyline points={line} className="chart-line" />
      {points.map((c, i) => !c.ok && (
        <circle key={c.id} cx={x(i)} cy={y(c.responseMs)} r="3.5" className="chart-fail" />
      ))}
      <text x={PAD.left} y={HEIGHT - 6} className="chart-label">
        {new Date(points[0].checkedAt).toLocaleTimeString()}
      </text>
      <text x={WIDTH - PAD.right} y={HEIGHT - 6} textAnchor="end" className="chart-label">
        {new Date(points[points.length - 1].checkedAt).toLocaleTimeString()}
      </text>
    </svg>
  );
}

// Round the axis maximum up to 1, 2 or 5 times a power of ten so the labels are readable.
function niceCeiling(value) {
  if (value <= 0) return 1;
  const magnitude = 10 ** Math.floor(Math.log10(value));
  const step = [1, 2, 5, 10].find((s) => s * magnitude >= value);
  return step * magnitude;
}
