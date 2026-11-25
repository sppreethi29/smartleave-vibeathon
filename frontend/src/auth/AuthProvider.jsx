import { useCallback, useEffect, useMemo, useState } from 'react'
import { AuthContext } from './AuthContext'
import { apiRequest, clearSession, readSession, saveSession } from '../api/client'

export function AuthProvider({ children }) {
  const [session, setSession] = useState(() => readSession())

  const logout = useCallback(() => {
    clearSession()
    setSession(null)
  }, [])

  const login = useCallback(async (email, password) => {
    const response = await apiRequest('/auth/login', {
      method: 'POST',
      body: { email, password },
      auth: false,
    })

    const expiresInSeconds = Number(response.expiresInSeconds)
    if (
      !response.accessToken
      || !['EMPLOYEE', 'MANAGER'].includes(response.role)
      || !Number.isFinite(expiresInSeconds)
      || expiresInSeconds <= 0
    ) {
      throw new Error('The server returned an invalid login response.')
    }

    const nextSession = {
      accessToken: response.accessToken,
      tokenType: response.tokenType || 'Bearer',
      expiresAt: Date.now() + expiresInSeconds * 1000,
      employeeId: response.employeeId,
      email: response.email,
      role: response.role,
    }
    saveSession(nextSession)
    setSession(nextSession)
    return nextSession
  }, [])

  const register = useCallback((details) => apiRequest('/auth/register', {
    method: 'POST',
    body: details,
    auth: false,
  }), [])

  useEffect(() => {
    const handleUnauthorized = () => setSession(null)
    window.addEventListener('smartleave:unauthorized', handleUnauthorized)
    return () => window.removeEventListener('smartleave:unauthorized', handleUnauthorized)
  }, [])

  useEffect(() => {
    if (!session) return undefined

    const remaining = session.expiresAt - Date.now()
    const timer = window.setTimeout(logout, Math.max(remaining, 0))
    return () => window.clearTimeout(timer)
  }, [session, logout])

  const value = useMemo(
    () => ({ session, login, logout, register }),
    [session, login, logout, register],
  )
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}
