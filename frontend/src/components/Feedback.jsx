import Icon from './Icon'

export function LoadingState({ label = 'Loading your information...' }) {
  return (
    <div className="feedback-card" role="status">
      <span className="spinner" />
      <span>{label}</span>
    </div>
  )
}

export function ErrorState({ message, onRetry }) {
  return (
    <div className="feedback-card feedback-error" role="alert">
      <div>
        <strong>We couldn't load this information</strong>
        <p>{message}</p>
      </div>
      {onRetry && <button className="button button-secondary button-small" onClick={onRetry}>Try again</button>}
    </div>
  )
}

export function EmptyState({ title, message, action }) {
  return (
    <div className="empty-state">
      <span className="empty-icon"><Icon name="calendar" size={22} /></span>
      <strong>{title}</strong>
      <p>{message}</p>
      {action}
    </div>
  )
}

export function StatusBadge({ status }) {
  return <span className={`status-badge status-${String(status).toLowerCase()}`}>{status}</span>
}
