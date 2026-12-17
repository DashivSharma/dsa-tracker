import { Check } from 'lucide-react'

const LABEL = { done: 'Done', today: 'Today', overdue: 'Overdue', upcoming: 'Upcoming' }

/** Status as a mark plus a word. Used in rows and the drawer. */
export default function StatusMark({ status, showLabel = true }) {
  return (
    <span className={`status status-${status}`}>
      <span className="status-icon" aria-hidden="true">
        {status === 'done' && <Check size={12} strokeWidth={2} />}
      </span>
      <span className={showLabel ? 'status-label' : 'sr-only'}>{LABEL[status]}</span>
    </span>
  )
}
