import { useState } from 'react'
import Icon from './Icon'

const employeeLinks = [
  { path: '/dashboard', label: 'Dashboard', icon: 'grid' },
  { path: '/apply', label: 'Apply for leave', icon: 'plus' },
  { path: '/history', label: 'My leave history', icon: 'calendar' },
]

const managerLinks = [
  { path: '/dashboard', label: 'Dashboard', icon: 'grid' },
  { path: '/employees', label: 'Employees', icon: 'people' },
]

const pageDetails = {
  '/dashboard': ['Dashboard', 'Your leave workspace at a glance'],
  '/apply': ['Apply for leave', 'Submit a leave request for review'],
  '/history': ['My leave history', 'Review your requests and manager comments'],
  '/employees': ['Employees', 'Your team and their available leave'],
}

function initials(email) {
  return email?.split('@')[0]?.split(/[._-]/).filter(Boolean).slice(0, 2).map((part) => part[0].toUpperCase()).join('') || 'U'
}

export default function AppShell({ session, path, onNavigate, onLogout, children }) {
  const [menuOpen, setMenuOpen] = useState(false)
  const links = session.role === 'MANAGER' ? managerLinks : employeeLinks
  const [title, subtitle] = pageDetails[path] || pageDetails['/dashboard']

  function navigate(event, destination) {
    event.preventDefault()
    onNavigate(destination)
    setMenuOpen(false)
  }

  return (
    <div className="app-shell">
      {menuOpen && <button className="sidebar-backdrop" aria-label="Close navigation" onClick={() => setMenuOpen(false)} />}
      <aside className={`sidebar ${menuOpen ? 'sidebar-open' : ''}`}>
        <a className="brand" href="/dashboard" onClick={(event) => navigate(event, '/dashboard')}>
          <span className="brand-mark"><Icon name="leaf" size={22} /></span>
          <span><strong>smartleave</strong><small>PEOPLE OPERATIONS</small></span>
        </a>
        <div className="sidebar-section-label">WORKSPACE</div>
        <nav className="side-nav" aria-label="Main navigation">
          {links.map((link) => (
            <a
              key={link.path}
              href={link.path}
              className={`nav-link ${path === link.path ? 'nav-link-active' : ''}`}
              aria-current={path === link.path ? 'page' : undefined}
              onClick={(event) => navigate(event, link.path)}
            >
              <Icon name={link.icon} size={19} />
              <span>{link.label}</span>
            </a>
          ))}
        </nav>
        <div className="sidebar-bottom">
          <div className="sidebar-help">
            <div className="help-dot" />
            <div><strong>Need a hand?</strong><span>Contact your manager</span></div>
          </div>
          <button className="logout-button" onClick={onLogout}>
            <Icon name="logout" size={18} /><span>Sign out</span>
          </button>
        </div>
      </aside>

      <main className="main-area">
        <header className="topbar">
          <button className="mobile-menu-button" onClick={() => setMenuOpen(true)} aria-label="Open navigation">
            <Icon name="menu" />
          </button>
          <div className="topbar-label"><span>SmartLeave</span><span className="breadcrumb-divider">/</span>{title}</div>
          <div className="topbar-user">
            <div className="avatar">{initials(session.email)}</div>
            <div className="topbar-user-copy"><strong>{session.email}</strong><span>{session.role === 'MANAGER' ? 'Manager' : 'Employee'}</span></div>
          </div>
        </header>
        <div className="page-content">
          <div className="page-heading">
            <div>
              <span className="eyebrow">{session.role === 'MANAGER' ? 'TEAM OVERVIEW' : 'YOUR WORKSPACE'}</span>
              <h1>{title}</h1>
              <p>{subtitle}</p>
            </div>
            {session.role === 'EMPLOYEE' && path !== '/apply' && (
              <a className="button button-primary heading-action" href="/apply" onClick={(event) => navigate(event, '/apply')}>
                <Icon name="plus" size={17} /> New request
              </a>
            )}
          </div>
          {children}
          <footer className="page-footer">SmartLeave <span>-</span> Leave management made clear</footer>
        </div>
      </main>
    </div>
  )
}
