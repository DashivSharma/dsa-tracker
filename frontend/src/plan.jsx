import { createContext, useCallback, useContext, useEffect, useMemo, useRef, useState } from 'react'
import { api } from './api.js'
import { localDate } from './date.js'
import { useAuth } from './auth.jsx'

const PlanContext = createContext(null)
export const usePlan = () => useContext(PlanContext)

/**
 * Holds the three read endpoints (roadmap, today, stats) for the signed-in user and reloads them after every save.
 * `today` is the browser's local date. It is refreshed when the tab becomes visible again, so a tab left open
 * overnight (or a return from LeetCode) shows the right day.
 */
export function PlanProvider({ children }) {
  const { user } = useAuth()
  const [today, setToday] = useState(localDate())
  const [data, setData] = useState({ roadmap: null, todayData: null, stats: null })
  const [status, setStatus] = useState('loading') // loading | ready | error
  const [error, setError] = useState(null)
  const latest = useRef(0)

  const load = useCallback(
    async (date = today) => {
      const ticket = ++latest.current
      try {
        const [roadmap, todayData, stats] = await Promise.all([api.roadmap(date), api.today(date), api.stats(date)])
        if (ticket !== latest.current) return // a newer load started; ignore this one
        setData({ roadmap, todayData, stats })
        setError(null)
        setStatus('ready')
      } catch (e) {
        if (ticket !== latest.current) return
        setError(e)
        setStatus((s) => (s === 'ready' ? 'ready' : 'error')) // keep showing old data if we have it
        throw e
      }
    },
    [today],
  )

  // Initial load, and again whenever the date or the user's start date changes.
  useEffect(() => {
    setStatus((s) => (s === 'ready' ? s : 'loading'))
    load().catch(() => {})
  }, [load, user?.startDate])

  useEffect(() => {
    const onVisible = () => {
      if (document.visibilityState !== 'visible') return
      const now = localDate()
      if (now !== today) setToday(now)
      else load().catch(() => {})
    }
    document.addEventListener('visibilitychange', onVisible)
    return () => document.removeEventListener('visibilitychange', onVisible)
  }, [today, load])

  const save = useCallback(
    async (itemKey, body) => {
      const day = await api.saveProgress(itemKey, body, today)
      await load().catch(() => {})
      return day
    },
    [today, load],
  )

  const value = useMemo(
    () => ({ today, ...data, status, error, reload: () => { setStatus('loading'); return load().catch(() => {}) }, save }),
    [today, data, status, error, load, save],
  )
  return <PlanContext.Provider value={value}>{children}</PlanContext.Provider>
}
