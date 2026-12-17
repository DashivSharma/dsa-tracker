import { useEffect, useRef } from 'react'
import { X } from 'lucide-react'

/** Side panel on desktop, full-height sheet on phones. Closes on Escape or a click outside, and returns focus. */
export default function Drawer({ title, onClose, children }) {
  const panel = useRef(null)

  useEffect(() => {
    const previous = document.activeElement
    panel.current?.querySelector('button, [href], input, textarea, select')?.focus()
    const onKey = (e) => {
      if (e.key === 'Escape') onClose()
      if (e.key !== 'Tab') return
      // Keep Tab inside the panel while it is open.
      const items = panel.current.querySelectorAll('button, [href], input, textarea, select, [tabindex]:not([tabindex="-1"])')
      if (!items.length) return
      const first = items[0]
      const last = items[items.length - 1]
      if (e.shiftKey && document.activeElement === first) {
        e.preventDefault()
        last.focus()
      } else if (!e.shiftKey && document.activeElement === last) {
        e.preventDefault()
        first.focus()
      }
    }
    document.addEventListener('keydown', onKey)
    document.body.style.overflow = 'hidden'
    return () => {
      document.removeEventListener('keydown', onKey)
      document.body.style.overflow = ''
      previous?.focus?.()
    }
  }, [onClose])

  return (
    <div className="drawer-backdrop" onMouseDown={(e) => e.target === e.currentTarget && onClose()}>
      <aside className="drawer" role="dialog" aria-modal="true" aria-label={title} ref={panel}>
        <button className="icon-btn drawer-close" onClick={onClose} aria-label="Close details">
          <X size={18} strokeWidth={1.5} />
        </button>
        {children}
      </aside>
    </div>
  )
}
