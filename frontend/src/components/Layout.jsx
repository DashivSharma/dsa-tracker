import { NavLink, Outlet } from 'react-router-dom'
import { CalendarCheck, ChartNoAxesColumn, LogOut, Route, Settings } from 'lucide-react'
import { useAuth } from '../auth.jsx'
import { usePlan } from '../plan.jsx'
import { ErrorState, Loading } from './States.jsx'

const NAV = [
  { to: '/', label: 'Today', icon: CalendarCheck, end: true },
  { to: '/roadmap', label: 'Roadmap', icon: Route },
  { to: '/progress', label: 'Progress', icon: ChartNoAxesColumn },
  { to: '/settings', label: 'Settings', icon: Settings },
]

export function Mark() {
  return (
    <svg width="20" height="20" viewBox="0 0 20 20" aria-hidden="true">
      <rect x="1" y="1" width="8" height="8" rx="2" fill="currentColor" />
      <rect x="11" y="1" width="8" height="8" rx="2" fill="var(--accent)" />
      <rect x="1" y="11" width="8" height="8" rx="2" fill="var(--accent)" />
      <rect x="11.75" y="11.75" width="6.5" height="6.5" rx="1.5" fill="none" stroke="var(--muted)" strokeWidth="1.5" />
    </svg>
  )
}

export default function Layout() {
  const { user, logout } = useAuth()
  const { roadmap, status, error, reload } = usePlan()

  return (
    <div className="shell">
      <a className="skip-link" href="#main">Skip to content</a>
      <aside className="sidebar">
        <div className="brand">
          <Mark />
          <span>DSA tracker</span>
        </div>
        <nav aria-label="Main">
          <ul className="nav">
            {NAV.map(({ to, label, icon: Icon, end }) => (
              <li key={to}>
                <NavLink to={to} end={end} className="nav-link">
                  <Icon size={16} strokeWidth={1.5} aria-hidden="true" />
                  <span>{label}</span>
                </NavLink>
              </li>
            ))}
          </ul>
        </nav>
        <div className="sidebar-foot">
          <div className="who">
            <span className="who-name">{user.name}</span>
            <span className="who-email">{user.email}</span>
          </div>
          <button className="nav-link nav-button" onClick={logout}>
            <LogOut size={16} strokeWidth={1.5} aria-hidden="true" />
            <span>Sign out</span>
          </button>
        </div>
      </aside>
      <main id="main" className="main" tabIndex="-1">
        {roadmap ? <Outlet /> : status === 'error' ? <ErrorState error={error} onRetry={reload} /> : <Loading />}
      </main>
    </div>
  )
}
