import { Component } from 'react'
import { Link, Navigate, Route, Routes } from 'react-router-dom'
import { useAuth } from './auth.jsx'
import { PlanProvider } from './plan.jsx'
import Layout from './components/Layout.jsx'
import { Loading } from './components/States.jsx'
import Login from './pages/Login.jsx'
import Today from './pages/Today.jsx'
import Roadmap from './pages/Roadmap.jsx'
import Progress from './pages/Progress.jsx'
import Settings from './pages/Settings.jsx'

function Protected({ children }) {
  const { user, booting } = useAuth()
  if (booting) return <Loading label="Signing you in" />
  if (!user) return <Navigate to="/login" replace />
  return <PlanProvider>{children}</PlanProvider>
}

function NotFound() {
  return (
    <div className="state">
      <p className="state-title">Page not found</p>
      <p className="state-body">That address doesn’t exist in this app.</p>
      <Link className="btn" to="/">Go to Today</Link>
    </div>
  )
}

/** Last resort: a render bug shows a message and a reload button instead of a blank page. */
class Boundary extends Component {
  state = { failed: false }
  static getDerivedStateFromError() {
    return { failed: true }
  }
  render() {
    if (!this.state.failed) return this.props.children
    return (
      <div className="state" role="alert">
        <p className="state-title">Something broke on this page</p>
        <p className="state-body">Reload to try again. Your saved progress is safe on the server.</p>
        <button className="btn" onClick={() => window.location.reload()}>Reload</button>
      </div>
    )
  }
}

export default function App() {
  const { booting } = useAuth()
  if (booting) return <Loading label="Signing you in" />
  return (
    <Boundary>
      <Routes>
        <Route path="/login" element={<Login />} />
        <Route element={<Protected><Layout /></Protected>}>
          <Route index element={<Today />} />
          <Route path="roadmap" element={<Roadmap />} />
          <Route path="progress" element={<Progress />} />
          <Route path="settings" element={<Settings />} />
          <Route path="*" element={<NotFound />} />
        </Route>
      </Routes>
    </Boundary>
  )
}
