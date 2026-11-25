import { useCallback, useEffect, useState } from 'react'
import { AuthProvider } from './auth/AuthProvider'
import { useAuth } from './auth/useAuth'
import AppShell from './components/AppShell'
import ApplyLeavePage from './pages/ApplyLeavePage'
import EmployeeDashboard from './pages/EmployeeDashboard'
import EmployeesPage from './pages/EmployeesPage'
import LeaveHistoryPage from './pages/LeaveHistoryPage'
import LoginPage from './pages/LoginPage'
import ManagerDashboard from './pages/ManagerDashboard'
import './App.css'

function Application() {
  const { session, logout } = useAuth()
  const [path, setPath] = useState(window.location.pathname)

  const navigate = useCallback((destination, replace = false) => {
    if (window.location.pathname !== destination) {
      const changeUrl = replace ? 'replaceState' : 'pushState'
      window.history[changeUrl]({}, '', destination)
    }
    setPath(destination)
  }, [])

  useEffect(() => {
    const handlePopState = () => setPath(window.location.pathname)
    window.addEventListener('popstate', handlePopState)
    return () => window.removeEventListener('popstate', handlePopState)
  }, [])

  const allowedPaths = session?.role === 'MANAGER'
    ? ['/dashboard', '/employees']
    : ['/dashboard', '/apply', '/history']
  const currentPath = !session
    ? '/login'
    : path === '/' || path === '/login' || !allowedPaths.includes(path)
      ? '/dashboard'
      : path

  useEffect(() => {
    if (path !== currentPath && window.location.pathname !== currentPath) {
      window.history.replaceState({}, '', currentPath)
    }
  }, [path, currentPath])

  if (!session) return <LoginPage onSuccess={() => navigate('/dashboard', true)} />

  let page
  if (session.role === 'MANAGER') {
    page = currentPath === '/employees'
      ? <EmployeesPage />
      : <ManagerDashboard onNavigate={navigate} />
  } else if (currentPath === '/apply') {
    page = <ApplyLeavePage onNavigate={navigate} />
  } else if (currentPath === '/history') {
    page = <LeaveHistoryPage />
  } else {
    page = <EmployeeDashboard onNavigate={navigate} />
  }

  return (
    <AppShell
      session={session}
      path={currentPath}
      onNavigate={navigate}
      onLogout={() => { logout(); navigate('/login', true) }}
    >
      {page}
    </AppShell>
  )
}

export default function App() {
  return <AuthProvider><Application /></AuthProvider>
}
