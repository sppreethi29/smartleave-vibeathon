import { useState } from 'react'
import { useAuth } from '../auth/useAuth'
import Icon from '../components/Icon'

export default function LoginPage({ onSuccess }) {
  const { login, register } = useAuth()
  const [mode, setMode] = useState('login')
  const [name, setName] = useState('')
  const [department, setDepartment] = useState('')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState('')
  const [submitting, setSubmitting] = useState(false)

  async function submit(event) {
    event.preventDefault()
    setError('')
    setSubmitting(true)
    try {
      const cleanEmail = email.trim()
      if (mode === 'register') {
        await register({
          name: name.trim(),
          email: cleanEmail,
          department: department.trim(),
          password,
        })
      }
      const session = await login(cleanEmail, password)
      onSuccess(session)
    } catch (loginError) {
      setError(loginError.message)
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <main className="login-page">
      <section className="login-story">
        <a className="brand login-brand" href="/login">
          <span className="brand-mark"><Icon name="leaf" size={22} /></span>
          <span><strong>smartleave</strong><small>PEOPLE OPERATIONS</small></span>
        </a>
        <div className="login-story-copy">
          <span className="welcome-kicker">TIME WELL SPENT</span>
          <h1>Make room<br />for what matters.</h1>
          <p>Plan time away with clarity. Keep your team in sync, and make every day count.</p>
        </div>
        <div className="login-illustration" aria-hidden="true">
          <div className="illustration-window"><div className="window-sun" /><div className="window-hill-one" /><div className="window-hill-two" /></div>
          <div className="illustration-leaf illustration-leaf-one" /><div className="illustration-leaf illustration-leaf-two" />
          <div className="illustration-card"><span className="illustration-card-check"><Icon name="check" size={15} /></span><span><b>Time to recharge</b><small>Your plans, in balance</small></span></div>
        </div>
        <div className="login-story-footer"><span>Simple leave management for better-balanced teams.</span><span>SmartLeave leave portal</span></div>
      </section>

      <section className="login-form-side">
        <div className="login-form-wrap">
          <div className="login-mobile-brand brand">
            <span className="brand-mark"><Icon name="leaf" size={22} /></span>
            <span><strong>smartleave</strong><small>PEOPLE OPERATIONS</small></span>
          </div>
          <span className="eyebrow">WELCOME BACK</span>
          <h2>{mode === 'register' ? 'Create your employee account' : 'Sign in to your account'}</h2>
          <p className="login-subtitle">{mode === 'register' ? 'Create an employee account to get started.' : 'Use your work email and password to continue.'}</p>

          {error && <div className="inline-alert" role="alert">{error}</div>}
          <form className="login-form" onSubmit={submit}>
            {mode === 'register' && (
              <>
                <label className="field">
                  <span>Full name</span>
                  <input
                    type="text"
                    autoComplete="name"
                    value={name}
                    onChange={(event) => setName(event.target.value)}
                    maxLength={100}
                    placeholder="Your name"
                    required
                  />
                </label>
                <label className="field">
                  <span>Department</span>
                  <input
                    type="text"
                    value={department}
                    onChange={(event) => setDepartment(event.target.value)}
                    maxLength={100}
                    placeholder="Your department"
                    required
                  />
                </label>
              </>
            )}
            <label className="field">
              <span>Work email</span>
              <input
                type="email"
                autoComplete="username"
                value={email}
                onChange={(event) => setEmail(event.target.value)}
                placeholder="you@company.com"
                required
              />
            </label>
            <label className="field">
              <span>Password</span>
              <input
                type="password"
                autoComplete="current-password"
                value={password}
                onChange={(event) => setPassword(event.target.value)}
                minLength={mode === 'register' ? 12 : undefined}
                maxLength={mode === 'register' ? 72 : undefined}
                placeholder="Enter your password"
                required
              />
            </label>
            <button type="submit" className="button button-primary login-submit" disabled={submitting}>
              {submitting
                ? <><span className="button-spinner" />{mode === 'register' ? 'Creating account...' : 'Signing in...'}</>
                : <>{mode === 'register' ? 'Create account' : 'Sign in'} <Icon name="arrow" size={17} /></>}
            </button>
          </form>
          <button
            type="button"
            className="auth-mode-switch"
            onClick={() => {
              setMode((current) => current === 'login' ? 'register' : 'login')
              setError('')
            }}
          >
            {mode === 'register' ? 'Already have an account? Sign in' : 'New to SmartLeave? Create an employee account'}
          </button>
          <div className="login-secure-note"><span className="secure-dot" />Your session is protected and automatically expires.</div>
        </div>
      </section>
    </main>
  )
}
