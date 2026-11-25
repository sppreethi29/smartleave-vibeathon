import { useCallback, useEffect, useMemo, useRef, useState } from 'react'
import { apiRequest } from '../api/client'
import { useAuth } from '../auth/useAuth'
import { ErrorState, LoadingState } from '../components/Feedback'
import { LeaveTable } from '../components/LeaveTable'
import Icon from '../components/Icon'

function BalanceCard({ label, balance, maxBalance, icon, tone }) {
  return (
    <article className={`balance-card balance-${tone}`}>
      <div className="balance-card-top">
        <span className="balance-icon"><Icon name={icon} size={19} /></span>
        <span className="balance-label">{label}</span>
      </div>
      <div className="balance-value">{balance}<span> days</span></div>
      <span className="balance-caption">Available balance</span>
      <div className="balance-track"><span style={{ width: `${Math.max(balance, 0) / maxBalance * 100}%` }} /></div>
    </article>
  )
}

export default function EmployeeDashboard({ onNavigate }) {
  const { session } = useAuth()
  const [data, setData] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const mountedRef = useRef(false)

  const fetchData = useCallback(async () => {
    const [profile, requests] = await Promise.all([
      apiRequest('/employees/me'),
      apiRequest('/leaves/mine'),
    ])
    return { profile, requests }
  }, [])

  const refresh = useCallback(async () => {
    try {
      const result = await fetchData()
      if (!mountedRef.current) return
      setData(result)
      setError('')
    } catch (requestError) {
      if (mountedRef.current) setError(requestError.message)
    } finally {
      if (mountedRef.current) setLoading(false)
    }
  }, [fetchData])

  const retry = useCallback(() => {
    setLoading(true)
    setError('')
    void refresh()
  }, [refresh])

  useEffect(() => {
    let ignore = false
    mountedRef.current = true

    async function fetchInitialData() {
      try {
        const result = await fetchData()
        if (!ignore) {
          setData(result)
          setError('')
        }
      } catch (requestError) {
        if (!ignore) setError(requestError.message)
      } finally {
        if (!ignore) setLoading(false)
      }
    }

    void fetchInitialData()
    return () => {
      ignore = true
      mountedRef.current = false
    }
  }, [fetchData])

  const counts = useMemo(() => {
    const requests = data?.requests || []
    return {
      total: requests.length,
      pending: requests.filter((request) => request.status === 'PENDING').length,
      approved: requests.filter((request) => request.status === 'APPROVED').length,
      rejected: requests.filter((request) => request.status === 'REJECTED').length,
      cancelled: requests.filter((request) => request.status === 'CANCELLED').length,
    }
  }, [data])

  if (loading) return <LoadingState label="Loading your dashboard..." />
  if (error) return <ErrorState message={error} onRetry={retry} />

  const profile = data.profile
  const recent = [...data.requests].sort((a, b) => b.startDate.localeCompare(a.startDate)).slice(0, 5)
  const chartItems = [
    { label: 'Approved', value: counts.approved, tone: 'green' },
    { label: 'Pending', value: counts.pending, tone: 'gold' },
    { label: 'Rejected', value: counts.rejected, tone: 'red' },
    { label: 'Cancelled', value: counts.cancelled, tone: 'gray' },
  ]
  const maxCount = Math.max(...chartItems.map((item) => item.value), 1)
  const maxBalance = Math.max(
    profile.annualLeaveBalance,
    profile.sickLeaveBalance,
    profile.casualLeaveBalance,
    1,
  )

  return (
    <div className="dashboard-stack">
      <section className="welcome-banner">
        <div>
          <span className="welcome-kicker">WELCOME BACK</span>
          <h2>{profile.name}</h2>
          <p>Here's your leave overview. Take a moment to plan time to recharge.</p>
        </div>
        <div className="welcome-art" aria-hidden="true">
          <div className="welcome-sun" /><div className="welcome-hill welcome-hill-back" /><div className="welcome-hill welcome-hill-front" />
        </div>
      </section>

      <section className="balance-grid" aria-label="Available leave balances">
        <BalanceCard label="Annual leave" balance={profile.annualLeaveBalance} maxBalance={maxBalance} icon="calendar" tone="green" />
        <BalanceCard label="Sick leave" balance={profile.sickLeaveBalance} maxBalance={maxBalance} icon="leaf" tone="blue" />
        <BalanceCard label="Casual leave" balance={profile.casualLeaveBalance} maxBalance={maxBalance} icon="clock" tone="gold" />
      </section>

      <section className="metric-grid" aria-label="Leave request summary">
        <article className="metric-card"><span className="metric-label">Total requests</span><strong>{counts.total}</strong><span className="metric-footnote">All time</span></article>
        <article className="metric-card"><span className="metric-label">Pending</span><strong>{counts.pending}</strong><span className="metric-footnote"><i className="metric-dot dot-pending" />Awaiting review</span></article>
        <article className="metric-card"><span className="metric-label">Approved</span><strong>{counts.approved}</strong><span className="metric-footnote"><i className="metric-dot dot-approved" />Ready to plan</span></article>
        <article className="metric-card"><span className="metric-label">Rejected</span><strong>{counts.rejected}</strong><span className="metric-footnote"><i className="metric-dot dot-rejected" />Reviewed by manager</span></article>
      </section>

      <section className="content-grid">
        <article className="panel recent-panel">
          <div className="panel-heading">
            <div><h2>Recent requests</h2><p>Your latest leave activity</p></div>
            <a className="text-link" href="/history" onClick={(event) => { event.preventDefault(); onNavigate('/history') }}>View history <Icon name="arrow" size={15} /></a>
          </div>
          <LeaveTable
            requests={recent}
            emptyTitle="A fresh start"
            emptyMessage="You haven't submitted any leave requests yet."
          />
        </article>
        <article className="panel chart-panel">
          <div className="panel-heading"><div><h2>Request overview</h2><p>Status breakdown</p></div><span className="chart-total">{counts.total} total</span></div>
          {counts.total === 0 ? (
            <div className="chart-empty">Your request activity will appear here.</div>
          ) : (
            <div className="bar-chart" aria-label="Leave request totals by status">
              {chartItems.map((item) => (
                <div className="bar-item" key={item.label}>
                  <div className="bar-value">{item.value}</div>
                  <div className="bar-track"><span className={`bar-fill bar-${item.tone}`} style={{ height: `${Math.max((item.value / maxCount) * 100, item.value ? 8 : 0)}%` }} /></div>
                  <span className="bar-label">{item.label}</span>
                </div>
              ))}
            </div>
          )}
        </article>
      </section>
      <span className="sr-only">Signed in as {session.email}</span>
    </div>
  )
}
