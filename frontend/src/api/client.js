const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL || 'https://smartleave-backend-production.up.railway.app/api').replace(/\/+$/, '')
const SESSION_KEY = 'smartleave.session'

export function readSession() {
  const saved = sessionStorage.getItem(SESSION_KEY)
  if (!saved) return null

  try {
    const session = JSON.parse(saved)
    if (
      !session.accessToken
      || !['EMPLOYEE', 'MANAGER'].includes(session.role)
      || !Number.isFinite(Number(session.expiresAt))
      || session.expiresAt <= Date.now()
    ) {
      sessionStorage.removeItem(SESSION_KEY)
      return null
    }
    return session
  } catch {
    sessionStorage.removeItem(SESSION_KEY)
    return null
  }
}

export function saveSession(session) {
  sessionStorage.setItem(SESSION_KEY, JSON.stringify(session))
}

export function clearSession() {
  sessionStorage.removeItem(SESSION_KEY)
}

export async function apiRequest(path, options = {}) {
  const { method = 'GET', body, auth = true } = options
  const session = auth ? readSession() : null
  const headers = new Headers()

  if (body !== undefined) headers.set('Content-Type', 'application/json')
  if (session?.accessToken) {
    headers.set('Authorization', `${session.tokenType || 'Bearer'} ${session.accessToken}`)
  }

  const response = await fetch(`${API_BASE_URL}${path}`, {
    method,
    headers,
    body: body === undefined ? undefined : JSON.stringify(body),
    cache: 'no-store',
  })

  if (response.status === 401 && session) {
    clearSession()
    window.dispatchEvent(new Event('smartleave:unauthorized'))
  }

  const contentType = response.headers.get('content-type') || ''
  const payload = contentType.includes('application/json')
    ? await response.json()
    : await response.text()

  if (!response.ok) {
    const message = typeof payload === 'object' && payload !== null
      ? payload.error || payload.message
      : payload
    const error = new Error(message || `Request failed (${response.status})`)
    error.status = response.status
    throw error
  }

  return payload
}
