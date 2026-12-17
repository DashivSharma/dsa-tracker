import { useMemo, useState } from 'react'
import { Navigate } from 'react-router-dom'
import { useAuth } from '../auth.jsx'
import { Mark } from '../components/Layout.jsx'
import Wall from '../components/Wall.jsx'
import { localDate, parseISO } from '../date.js'

const DEFAULT_START = '2026-12-16'

/** A plan-shaped wall with nothing done: 312 question days and every Sunday as a revision day. Not real data. */
function sampleDays(start) {
  const days = []
  let q = 1
  let r = 1
  for (let i = 0; i < 365; i++) {
    const d = parseISO(start)
    d.setDate(d.getDate() + i)
    const iso = localDate(d)
    const sunday = d.getDay() === 0
    days.push({
      dayNumber: i + 1,
      date: iso,
      type: sunday ? 'revision' : 'question',
      itemKey: sunday ? `R${r++}` : `Q${q++}`,
      question: null,
      progress: { done: false },
      status: 'upcoming',
    })
  }
  return days
}

export default function Login() {
  const { user, login, register } = useAuth()
  const [mode, setMode] = useState('login')
  const [form, setForm] = useState({ name: '', email: '', password: '', startDate: DEFAULT_START })
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState(null)
  const [fields, setFields] = useState({})
  const days = useMemo(() => sampleDays(DEFAULT_START), [])

  if (user) return <Navigate to="/" replace />

  const set = (k) => (e) => setForm((f) => ({ ...f, [k]: e.target.value }))
  const isRegister = mode === 'register'

  async function onSubmit(e) {
    e.preventDefault()
    setBusy(true)
    setError(null)
    setFields({})
    try {
      if (isRegister) {
        await register({ name: form.name, email: form.email, password: form.password, startDate: form.startDate || null })
      } else {
        await login(form.email, form.password)
      }
    } catch (err) {
      setError(err.message)
      setFields(err.fields || {})
    } finally {
      setBusy(false)
    }
  }

  return (
    <div className="auth">
      <section className="auth-intro" aria-label="About the plan">
        <div className="brand">
          <Mark />
          <span>DSA tracker</span>
        </div>
        <h1>365 days, one question a day</h1>
        <p>
          Easy problems first, solved in Java. Every Sunday is for revision. Miss a day and the question waits for you
          instead of disappearing.
        </p>
        <div className="auth-wall" aria-hidden="true">
          <Wall days={days} size="sm" />
        </div>
      </section>

      <section className="auth-card" aria-label={isRegister ? 'Create account' : 'Sign in'}>
        <div className="tabs" role="tablist">
          <button role="tab" aria-selected={!isRegister} className="tab" onClick={() => { setMode('login'); setError(null); setFields({}) }}>
            Sign in
          </button>
          <button role="tab" aria-selected={isRegister} className="tab" onClick={() => { setMode('register'); setError(null); setFields({}) }}>
            Create account
          </button>
        </div>

        <form onSubmit={onSubmit} noValidate>
          {isRegister && (
            <div className="field">
              <label htmlFor="name">Name</label>
              <input id="name" autoComplete="name" value={form.name} onChange={set('name')} required aria-invalid={Boolean(fields.name)} />
              {fields.name && <p className="field-error">{fields.name}</p>}
            </div>
          )}
          <div className="field">
            <label htmlFor="email">Email</label>
            <input id="email" type="email" autoComplete="email" value={form.email} onChange={set('email')} required aria-invalid={Boolean(fields.email)} />
            {fields.email && <p className="field-error">{fields.email}</p>}
          </div>
          <div className="field">
            <label htmlFor="password">Password</label>
            <input
              id="password"
              type="password"
              autoComplete={isRegister ? 'new-password' : 'current-password'}
              value={form.password}
              onChange={set('password')}
              required
              aria-invalid={Boolean(fields.password)}
            />
            {isRegister && !fields.password && <p className="hint">8 to 72 characters</p>}
            {fields.password && <p className="field-error">{fields.password}</p>}
          </div>
          {isRegister && (
            <div className="field">
              <label htmlFor="start">Start date</label>
              <input id="start" type="date" value={form.startDate} onChange={set('startDate')} />
              <p className="hint">You can change this later in Settings</p>
            </div>
          )}

          {error && !Object.keys(fields).length && (
            <p className="form-error" role="alert">{error}</p>
          )}

          <button className="btn btn-primary btn-lg btn-block" type="submit" disabled={busy}>
            {busy ? 'Please wait' : isRegister ? 'Create account' : 'Sign in'}
          </button>
        </form>
      </section>
    </div>
  )
}
