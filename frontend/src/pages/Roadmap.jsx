import { useMemo, useState } from 'react'
import { usePlan } from '../plan.jsx'
import { formatMedium } from '../date.js'
import ItemEditor from '../components/ItemEditor.jsx'
import Drawer from '../components/Drawer.jsx'
import KeyTag from '../components/KeyTag.jsx'
import Difficulty from '../components/Difficulty.jsx'
import StatusMark from '../components/StatusMark.jsx'
import { Empty } from '../components/States.jsx'

const NO_FILTERS = { topic: '', difficulty: '', status: '', flagged: false }

export default function Roadmap() {
  const { roadmap } = usePlan()
  const [filters, setFilters] = useState(NO_FILTERS)
  const [openKey, setOpenKey] = useState(null)
  const open = openKey && roadmap.find((d) => d.itemKey === openKey)

  // Revision days have no phase of their own: they join the phase of the question before them.
  const days = useMemo(() => {
    let current = null
    const out = roadmap.map((d) => {
      if (d.question) current = d.question
      return { ...d, phaseNumber: current?.phaseNumber ?? null, phase: current?.phase ?? null }
    })
    const first = out.find((d) => d.phaseNumber)
    out.forEach((d) => {
      if (d.phaseNumber == null) Object.assign(d, { phaseNumber: first.phaseNumber, phase: first.phase })
    })
    return out
  }, [roadmap])

  // Pattern groups, listed under the topic they belong to, in plan order.
  const topicGroups = useMemo(() => {
    const groups = new Map()
    for (const d of roadmap) {
      if (!d.question) continue
      if (!groups.has(d.question.phase)) groups.set(d.question.phase, new Set())
      groups.get(d.question.phase).add(d.question.topic)
    }
    return [...groups].map(([phase, set]) => [phase, [...set]])
  }, [roadmap])
  const filtering = filters.topic || filters.difficulty || filters.status || filters.flagged

  const visible = days.filter((d) => {
    if (filters.status && d.status !== filters.status) return false
    if (filters.flagged && !d.progress.needsRevision) return false
    if ((filters.topic || filters.difficulty) && !d.question) return false // revision days have neither
    if (filters.topic && d.question.topic !== filters.topic) return false
    if (filters.difficulty && d.question.difficulty !== filters.difficulty) return false
    return true
  })

  const phases = useMemo(() => {
    const map = new Map()
    for (const d of visible) {
      if (!map.has(d.phaseNumber)) map.set(d.phaseNumber, { number: d.phaseNumber, name: d.phase, weeks: new Map() })
      const week = Math.floor((d.dayNumber - 1) / 7) + 1
      const weeks = map.get(d.phaseNumber).weeks
      if (!weeks.has(week)) weeks.set(week, [])
      weeks.get(week).push(d)
    }
    return [...map.values()]
  }, [visible])

  const phaseTotals = useMemo(() => {
    const t = {}
    for (const d of days) {
      if (!d.question) continue
      const x = (t[d.phaseNumber] ||= { done: 0, total: 0 })
      x.total++
      if (d.progress.done) x.done++
    }
    return t
  }, [days])

  const set = (k) => (e) => setFilters((f) => ({ ...f, [k]: e.target.type === 'checkbox' ? e.target.checked : e.target.value }))

  return (
    <div className="page">
      <header className="page-head">
        <h1>Roadmap</h1>
        <p className="muted">All {roadmap.length} days, in order. Select a day to open it.</p>
      </header>

      <div className="toolbar">
      <form className="filters" onSubmit={(e) => e.preventDefault()} aria-label="Filters">
        <div className="field">
          <label htmlFor="f-topic">Topic</label>
          <select id="f-topic" value={filters.topic} onChange={set('topic')}>
            <option value="">All topics</option>
            {topicGroups.map(([phase, list]) => (
              <optgroup key={phase} label={phase}>
                {list.map((t) => <option key={t}>{t}</option>)}
              </optgroup>
            ))}
          </select>
        </div>
        <div className="field">
          <label htmlFor="f-diff">Difficulty</label>
          <select id="f-diff" value={filters.difficulty} onChange={set('difficulty')}>
            <option value="">All</option>
            <option>Easy</option>
            <option>Medium</option>
            <option>Hard</option>
          </select>
        </div>
        <div className="field">
          <label htmlFor="f-status">Status</label>
          <select id="f-status" value={filters.status} onChange={set('status')}>
            <option value="">All</option>
            <option value="done">Done</option>
            <option value="today">Today</option>
            <option value="overdue">Overdue</option>
            <option value="upcoming">Upcoming</option>
          </select>
        </div>
        <label className="check">
          <input type="checkbox" checked={filters.flagged} onChange={set('flagged')} />
          Needs revision
        </label>
        {filtering && (
          <button type="button" className="btn btn-quiet" onClick={() => setFilters(NO_FILTERS)}>
            Clear filters
          </button>
        )}
      </form>

      <p className="muted result-count" aria-live="polite">
        Showing {visible.length} of {roadmap.length} days
      </p>
      </div>

      {visible.length === 0 ? (
        <Empty
          title="No days match these filters"
          action={<button className="btn" onClick={() => setFilters(NO_FILTERS)}>Clear filters</button>}
        >
          Try a different topic or status, or clear the filters to see the whole plan.
        </Empty>
      ) : (
        phases.map((ph) => (
          <details className="phase" key={ph.number} open>
            <summary>
              <span className="phase-name">Phase {ph.number}: {ph.name}</span>
              <span className="phase-count">
                {phaseTotals[ph.number].done} of {phaseTotals[ph.number].total} done
              </span>
            </summary>
            {[...ph.weeks.entries()].map(([week, items]) => (
              <div className="week" key={week}>
                <h3 className="week-title">Week {week}</h3>
                <ul className="rows">
                  {items.map((d) => (
                    <li key={d.itemKey}>
                      <button className="row" onClick={() => setOpenKey(d.itemKey)}>
                        <StatusMark status={d.status} />
                        <KeyTag>{d.itemKey}</KeyTag>
                        {d.question ? (
                          <>
                            <span className="row-title">{d.question.title}</span>
                            <Difficulty level={d.question.difficulty} />
                            <span className="row-topic">{d.question.topic}</span>
                          </>
                        ) : (
                          <>
                            <span className="row-title muted">Revision day</span>
                            <span />
                            <span />
                          </>
                        )}
                        <span className="row-date">{formatMedium(d.date)}</span>
                      </button>
                    </li>
                  ))}
                </ul>
              </div>
            ))}
          </details>
        ))
      )}

      {open && (
        <Drawer title={open.question ? open.question.title : 'Revision day'} onClose={() => setOpenKey(null)}>
          <ItemEditor key={open.itemKey} day={open} />
        </Drawer>
      )}
    </div>
  )
}
