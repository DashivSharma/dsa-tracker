import { useMemo, useRef, useState } from 'react'
import { formatMedium, mondayIndex, monthName } from '../date.js'

const WEEKDAYS = ['Mon', '', 'Wed', '', 'Fri', '', 'Sun']

/**
 * The 365-day wall: the whole plan as one calendar grid, one column per week, Monday at the top.
 * Done days are filled, today is outlined, overdue days have a red outline, Sundays (revision) are round.
 * Arrow keys move between days; only one cell is in the tab order.
 */
export default function Wall({ days, size = 'lg', onSelect, selectedKey }) {
  const [focusIdx, setFocusIdx] = useState(() => Math.max(0, days.findIndex((d) => d.status === 'today')))
  const [caption, setCaption] = useState(null)
  const refs = useRef([])

  const { offset, cols, months } = useMemo(() => {
    const offset = mondayIndex(days[0].date)
    const cols = Math.ceil((offset + days.length) / 7)
    const months = []
    let lastMonth = ''
    for (let c = 0; c < cols; c++) {
      const first = days[Math.max(0, c * 7 - offset)]
      const m = monthName(first.date)
      if (m !== lastMonth) months.push({ col: c + 1, label: m })
      lastMonth = m
    }
    return { offset, cols, months }
  }, [days])

  const describe = (d) => {
    const what = d.question ? `${d.itemKey} ${d.question.title}` : `${d.itemKey} revision day`
    const when = d.progress.done && d.progress.completedOn !== d.date ? `done ${formatMedium(d.progress.completedOn)}` : d.status
    return `${formatMedium(d.date)}, ${what}, ${when}`
  }

  const onKeyDown = (e, i) => {
    const step = { ArrowDown: 1, ArrowUp: -1, ArrowRight: 7, ArrowLeft: -7 }[e.key]
    if (!step) return
    e.preventDefault()
    const next = Math.min(days.length - 1, Math.max(0, i + step))
    setFocusIdx(next)
    refs.current[next]?.focus()
  }

  const counts = days.reduce((n, d) => n + (d.progress.done ? 1 : 0), 0)

  return (
    <figure className={`wall wall-${size}`} style={{ '--cols': cols }}>
      <div className="wall-scroll">
        <div className="wall-inner">
          <div className="wall-months" aria-hidden="true">
            {months.map((m) => (
              <span key={m.col} style={{ gridColumn: m.col }}>
                {m.label}
              </span>
            ))}
          </div>
          <div className="wall-body">
            <div className="wall-weekdays" aria-hidden="true">
              {WEEKDAYS.map((w, i) => (
                <span key={i}>{w}</span>
              ))}
            </div>
            <div className="wall-grid" role="group" aria-label={`365-day plan, ${counts} days done`}>
              {Array.from({ length: offset }, (_, i) => (
                <span key={`gap-${i}`} aria-hidden="true" />
              ))}
              {days.map((d, i) => (
                <button
                  key={d.itemKey}
                  ref={(el) => (refs.current[i] = el)}
                  type="button"
                  tabIndex={i === focusIdx ? 0 : -1}
                  className={[
                    'cell',
                    `is-${d.status}`,
                    d.type === 'revision' ? 'is-revision' : '',
                    selectedKey === d.itemKey ? 'is-selected' : '',
                  ].join(' ')}
                  aria-label={describe(d)}
                  onClick={() => onSelect?.(d)}
                  onFocus={() => {
                    setFocusIdx(i)
                    setCaption(d)
                  }}
                  onBlur={() => setCaption(null)}
                  onMouseEnter={() => setCaption(d)}
                  onMouseLeave={() => setCaption(null)}
                  onKeyDown={(e) => onKeyDown(e, i)}
                />
              ))}
            </div>
          </div>
        </div>
      </div>
      <figcaption className="wall-caption" aria-hidden="true">
        {caption ? describe(caption) : <WallLegend />}
      </figcaption>
    </figure>
  )
}

function WallLegend() {
  return (
    <span className="legend">
      <span className="legend-item"><span className="cell is-done" /> Done</span>
      <span className="legend-item"><span className="cell is-today" /> Today</span>
      <span className="legend-item"><span className="cell is-overdue" /> Overdue</span>
      <span className="legend-item"><span className="cell is-upcoming" /> Upcoming</span>
      <span className="legend-item"><span className="cell is-upcoming is-revision" /> Sunday revision</span>
    </span>
  )
}
