import { useEffect, useRef, useState } from 'react'
import { ExternalLink } from 'lucide-react'
import { usePlan } from '../plan.jsx'
import { formatMedium } from '../date.js'
import { practiceLinks } from '../links.js'
import KeyTag from './KeyTag.jsx'
import Difficulty from './Difficulty.jsx'
import StatusMark from './StatusMark.jsx'

/**
 * Everything you do with one item: open it, write notes, log time, flag it, mark it done.
 * Used as the hero on Today and inside the details drawer. Pass key={day.itemKey} so it resets per item.
 */
export default function ItemEditor({ day, variant = 'panel' }) {
  const { save, today } = usePlan()
  const p = day.progress
  const q = day.question

  const [notes, setNotes] = useState(p.notes)
  const [time, setTime] = useState(p.timeMinutes ?? '')
  const [flag, setFlag] = useState(p.needsRevision)
  const [busy, setBusy] = useState(false)
  const [msg, setMsg] = useState(null)
  const [returnedFrom, setReturnedFrom] = useState(null)
  const waitingOn = useRef(null)

  // After opening LeetCode or GeeksforGeeks in a new tab, ask once when the user comes back to this tab.
  useEffect(() => {
    const onVisible = () => {
      if (document.visibilityState === 'visible' && waitingOn.current) {
        setReturnedFrom(waitingOn.current)
        waitingOn.current = null
      }
    }
    document.addEventListener('visibilitychange', onVisible)
    return () => document.removeEventListener('visibilitychange', onVisible)
  }, [])

  const dirty = notes !== p.notes || String(time) !== String(p.timeMinutes ?? '') || flag !== p.needsRevision

  async function submit(extra = {}, okText = 'Saved') {
    const minutes = time === '' ? 0 : Number(time)
    if (!Number.isInteger(minutes) || minutes < 0 || minutes > 1440) {
      setMsg({ kind: 'error', text: 'Enter time as whole minutes, from 0 to 1,440.' })
      return
    }
    setBusy(true)
    setMsg(null)
    try {
      await save(day.itemKey, { notes, timeMinutes: minutes, needsRevision: flag, ...extra })
      setMsg({ kind: 'ok', text: okText })
      setReturnedFrom(null)
    } catch (e) {
      setMsg({ kind: 'error', text: `${e.message} Your notes are still here, so try again.` })
    } finally {
      setBusy(false)
    }
  }

  const hero = variant === 'hero'
  const titleId = `title-${day.itemKey}-${variant}`

  return (
    <article className={`editor editor-${variant}`} aria-labelledby={titleId}>
      <header className="editor-head">
        <div className="editor-meta">
          <KeyTag>{day.itemKey}</KeyTag>
          <StatusMark status={day.status} />
          <span className="muted">{formatMedium(day.date)}</span>
        </div>
        {q ? (
          <>
            <h2 id={titleId} className={hero ? 'editor-title editor-title-hero' : 'editor-title'}>{q.title}</h2>
            <div className="editor-sub">
              <Difficulty level={q.difficulty} />
              <span>{q.topic}</span>
              <span className="muted">{q.phase}</span>
            </div>
          </>
        ) : (
          <>
            <h2 id={titleId} className="editor-title">Revision day</h2>
            <p className="editor-sub muted">
              Redo questions you flagged, or any from the past week. Mark the day done when you finish.
            </p>
          </>
        )}
      </header>

      {q && (
        <div className="link-row">
          {practiceLinks(q).map((l, i) => (
            <a
              key={l.id}
              className={i === 0 ? 'btn btn-primary btn-lg' : 'btn btn-lg'}
              href={l.href}
              target="_blank"
              rel="noopener noreferrer"
              onClick={() => {
                if (!p.done) waitingOn.current = l.site
              }}
            >
              {l.label}
              <ExternalLink size={16} strokeWidth={1.5} aria-hidden="true" />
              <span className="sr-only"> (opens in a new tab)</span>
            </a>
          ))}
        </div>
      )}

      {returnedFrom && !p.done && (
        <div className="notice" role="status">
          <p>You’re back from {returnedFrom}. Did you solve it?</p>
          <div className="notice-actions">
            <button className="btn btn-primary" disabled={busy} onClick={() => submit({ done: true, completedOn: today }, 'Marked done')}>
              Yes, mark done
            </button>
            <button className="btn" onClick={() => setReturnedFrom(null)}>
              Not yet
            </button>
          </div>
        </div>
      )}

      <div className="field">
        <label htmlFor={`notes-${day.itemKey}-${variant}`}>Notes</label>
        <textarea
          id={`notes-${day.itemKey}-${variant}`}
          rows={hero ? 6 : 5}
          value={notes}
          maxLength={20000}
          placeholder="Approach, mistakes, edge cases"
          onChange={(e) => setNotes(e.target.value)}
        />
      </div>

      <div className="field-row">
        <div className="field field-narrow">
          <label htmlFor={`time-${day.itemKey}-${variant}`}>Time taken, in minutes</label>
          <input
            id={`time-${day.itemKey}-${variant}`}
            type="number"
            inputMode="numeric"
            min="0"
            max="1440"
            value={time}
            onChange={(e) => setTime(e.target.value)}
          />
        </div>
        <label className="switch">
          <input type="checkbox" checked={flag} onChange={(e) => setFlag(e.target.checked)} />
          <span className="switch-track" aria-hidden="true" />
          <span>
            Needs revision
            <span className="hint">Shows up on your Sunday revision list</span>
          </span>
        </label>
      </div>

      <div className="editor-actions">
        {p.done ? (
          <button className="btn" disabled={busy} onClick={() => submit({ done: false }, 'Marked not done')}>
            Mark as not done
          </button>
        ) : (
          <button className="btn btn-primary" disabled={busy} onClick={() => submit({ done: true, completedOn: today }, 'Marked done')}>
            Mark done
          </button>
        )}
        <button className="btn" disabled={busy || !dirty} onClick={() => submit()}>
          Save notes
        </button>
        <span className={msg?.kind === 'error' ? 'msg msg-error' : 'msg'} role={msg?.kind === 'error' ? 'alert' : 'status'}>
          {msg?.text}
          {!msg && p.done && (
            <>
              Done on {formatMedium(p.completedOn)}
              {p.completedOn !== day.date && `, scheduled ${formatMedium(day.date)}`}
            </>
          )}
        </span>
      </div>
    </article>
  )
}
