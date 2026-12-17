export default function ProgressBar({ done, total, label }) {
  const pct = total ? Math.round((done / total) * 100) : 0
  return (
    <div
      className="bar"
      role="progressbar"
      aria-label={label}
      aria-valuemin={0}
      aria-valuemax={total}
      aria-valuenow={done}
    >
      <div className="bar-fill" style={{ width: `${pct}%` }} />
    </div>
  )
}
