// Thin wrapper around fetch for the Spring Boot API. One place for the base URL, the token and error messages.

const BASE = (import.meta.env.VITE_API_URL || 'http://localhost:8080').replace(/\/+$/, '')
const TOKEN_KEY = 'dsa.token'

export const getToken = () => localStorage.getItem(TOKEN_KEY)
export const setToken = (t) => (t ? localStorage.setItem(TOKEN_KEY, t) : localStorage.removeItem(TOKEN_KEY))

let onUnauthorized = () => {}
/** Called when the server rejects our token, so the app can send the user back to sign in. */
export const setUnauthorizedHandler = (fn) => {
  onUnauthorized = fn
}

export class ApiError extends Error {
  constructor(message, status, fields) {
    super(message)
    this.status = status
    this.fields = fields || {}
  }
}

async function request(path, { method = 'GET', body, query, auth = true } = {}) {
  const qs = query ? '?' + new URLSearchParams(query) : ''
  const headers = {}
  if (body !== undefined) headers['Content-Type'] = 'application/json'
  const token = getToken()
  if (auth && token) headers.Authorization = `Bearer ${token}`

  let res
  try {
    res = await fetch(BASE + path + qs, {
      method,
      headers,
      body: body !== undefined ? JSON.stringify(body) : undefined,
    })
  } catch {
    throw new ApiError(
      `Can't reach the server at ${BASE}. Check your connection and that the backend is running, then try again.`,
      0,
    )
  }

  let data = null
  try {
    data = await res.json()
  } catch {
    /* empty body, e.g. a bare 401 */
  }

  if (!res.ok) {
    if (res.status === 401 && auth) onUnauthorized()
    const fallback =
      res.status === 401
        ? 'Your session has expired. Sign in again.'
        : `The server returned an error (${res.status}). Try again in a moment.`
    throw new ApiError(data?.error || fallback, res.status, data?.fields)
  }
  return data
}

export const api = {
  register: (body) => request('/api/auth/register', { method: 'POST', body, auth: false }),
  login: (body) => request('/api/auth/login', { method: 'POST', body, auth: false }),
  me: () => request('/api/me'),
  updateMe: (body) => request('/api/me', { method: 'PUT', body }),
  roadmap: (today) => request('/api/roadmap', { query: { today } }),
  today: (today) => request('/api/today', { query: { today } }),
  stats: (today) => request('/api/stats', { query: { today } }),
  saveProgress: (itemKey, body, today) =>
    request(`/api/progress/${encodeURIComponent(itemKey)}`, { method: 'PUT', body, query: { today } }),
}
