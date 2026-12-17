import { TriangleAlert } from 'lucide-react'

export function Loading({ label = 'Loading your plan' }) {
  return (
    <div className="state" role="status">
      <p className="state-title">{label}</p>
    </div>
  )
}

export function ErrorState({ error, onRetry }) {
  return (
    <div className="state state-error" role="alert">
      <TriangleAlert size={20} strokeWidth={1.5} aria-hidden="true" />
      <p className="state-title">Couldn’t load your plan</p>
      <p className="state-body">{error?.message || 'Something went wrong.'}</p>
      {onRetry && (
        <button className="btn" onClick={onRetry}>
          Try again
        </button>
      )}
    </div>
  )
}

export function Empty({ title, children, action }) {
  return (
    <div className="state">
      <p className="state-title">{title}</p>
      {children && <p className="state-body">{children}</p>}
      {action}
    </div>
  )
}
