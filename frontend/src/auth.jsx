import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react'
import { api, getToken, setToken, setUnauthorizedHandler } from './api.js'

const AuthContext = createContext(null)
export const useAuth = () => useContext(AuthContext)

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null)
  const [booting, setBooting] = useState(Boolean(getToken()))

  const clear = useCallback(() => {
    setToken(null)
    setUser(null)
  }, [])

  useEffect(() => {
    setUnauthorizedHandler(clear)
  }, [clear])

  // If a token is saved, find out who it belongs to before showing anything.
  useEffect(() => {
    if (!getToken()) return
    api
      .me()
      .then(setUser)
      .catch(() => clear())
      .finally(() => setBooting(false))
  }, [clear])

  const finish = (res) => {
    setToken(res.token)
    setUser(res.user)
  }

  const value = useMemo(
    () => ({
      user,
      booting,
      login: async (email, password) => finish(await api.login({ email, password })),
      register: async (body) => finish(await api.register(body)),
      updateProfile: async (body) => setUser(await api.updateMe(body)),
      logout: clear,
    }),
    [user, booting, clear],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}
