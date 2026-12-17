import { useState } from 'react'
import { useAuth } from '../auth.jsx'
import { getTheme, setTheme } from '../theme.js'
import { formatLong } from '../date.js'

const THEMES = [
  { id: 'system', label: 'System' },
  { id: 'light', label: 'Light' },
  { id: 'dark', label: 'Dark' },
]

export default function Settings() {
  const { user, updateProfile, logout } = useAuth()
  const [name, setName] = useState(user.name)
  const [startDate, setStartDate] = useState(user.startDate)
  const [theme, setThemeState] = useState(getTheme())
  const [busy, setBusy] = useState(false)
  const [msg, setMsg] = useState(null)
  const [fields, setFields] = useState({})

  const dirty = name !== user.name || startDate !== user.startDate

  async function onSubmit(e) {
    e.preventDefault()
    setBusy(true)
    setMsg(null)
    setFields({})
    try {
      await updateProfile({ name, startDate })
      setMsg({ kind: 'ok', text: 'Saved' })
    } catch (err) {
      setMsg({ kind: 'error', text: err.message })
      setFields(err.fields || {})
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="page page-narrow">
      <header className="page-head">
        <h1>Settings</h1>
      </header>

      <section className="block" aria-labelledby="profile-h">
        <h2 id="profile-h" className="block-title">Profile</h2>
        <form onSubmit={onSubmit} noValidate>
          <div className="field">
            <label htmlFor="s-email">Email</label>
            <input id="s-email" value={user.email} disabled />
          </div>
          <div className="field">
            <label htmlFor="s-name">Name</label>
            <input id="s-name" value={name} onChange={(e) => setName(e.target.value)} autoComplete="name" aria-invalid={Boolean(fields.name)} />
            {fields.name && <p className="field-error">{fields.name}</p>}
          </div>
          <div className="field">
            <label htmlFor="s-start">Start date</label>
            <input id="s-start" type="date" value={startDate} onChange={(e) => setStartDate(e.target.value)} aria-invalid={Boolean(fields.startDate)} />
            {fields.startDate && <p className="field-error">{fields.startDate}</p>}
            <p className="hint">
              Day 1 is {startDate ? formatLong(startDate) : 'not set'}. Changing it moves every day on the roadmap. Questions
              you have finished stay done, and Sundays stay revision days.
            </p>
          </div>
          <div className="editor-actions">
            <button className="btn btn-primary" type="submit" disabled={busy || !dirty || !startDate || !name.trim()}>
              Save changes
            </button>
            <span className={msg?.kind === 'error' ? 'msg msg-error' : 'msg'} role={msg?.kind === 'error' ? 'alert' : 'status'}>
              {msg?.text}
            </span>
          </div>
        </form>
      </section>

      <section className="block" aria-labelledby="theme-h">
        <h2 id="theme-h" className="block-title">Appearance</h2>
        <div className="segmented" role="radiogroup" aria-label="Theme">
          {THEMES.map((t) => (
            <button
              key={t.id}
              role="radio"
              aria-checked={theme === t.id}
              className="segment"
              onClick={() => {
                setTheme(t.id)
                setThemeState(t.id)
              }}
            >
              {t.label}
            </button>
          ))}
        </div>
        <p className="hint">System follows your device setting.</p>
      </section>

      <section className="block" aria-labelledby="account-h">
        <h2 id="account-h" className="block-title">Account</h2>
        <button className="btn" onClick={logout}>Sign out</button>
        <p className="hint">Your progress is stored on the server, so you can sign back in from any device.</p>
      </section>
    </div>
  )
}
