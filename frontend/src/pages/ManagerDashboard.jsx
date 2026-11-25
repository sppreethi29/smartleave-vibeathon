import { useCallback, useEffect, useMemo, useRef, useState } from 'react'
import { apiRequest } from '../api/client'
import { ErrorState, EmptyState, LoadingState, StatusBadge } from '../components/Feedback'
import { formatDate } from '../utils/date'
import Icon from '../components/Icon'

function PendingRequestRow({ request, busy, onDecision }) {
  const [comment, setComment] = useState('')

  return (
    <article className="pending-request">
      <div className="pending-request-main">
        <div className="employee-avatar">{request.employeeName?.split(' ').map((part) => part[0]).slice(0, 2).join('').toUpperCase() || 'E'}</div>
        <div className="pending-employee"><strong>{request.employeeName}</strong><span>Request #{request.id} - {request.leaveType.toLowerCase()} leave</span></div>
        <div className="pending-dates"><strong>{formatDate(request.startDate)} to {formatDate(request.endDate)}</strong><span>{request.totalDays} {request.totalDays === 1 ? 'day' : 'days'}</span></div>
        <StatusBadge status={request.status} />
      </div>
      <p className="pending-reason">{request.reason}</p>
      <div className="decision-row">
        <input
          type="text"
          value={comment}
          maxLength={500}
          onChange={(event) => setComment(event.target.value)}
          placeholder="Add a manager comment (optional)"
          aria-label={`Manager comment for request ${request.id}`}
        />
        <button className="button button-approve" disabled={busy} onClick={() => onDecision(request.id, 'approve', comment)}>
          <Icon name="check" size={16} />{busy ? 'Saving...' : 'Approve'}
        </button>
        <button className="button button-reject" disabled={busy} onClick={() => onDecision(request.id, 'reject', comment)}>
          <Icon name="x" size={16} />Reject
        </button>
      </div>
    </article>
  )
}

export default function ManagerDashboard({ onNavigate }) {
  const [data, setData] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [actionError, setActionError] = useState('')
  const [busyId, setBusyId] = useState(null)
  const mountedRef = useRef(false)

  const fetchData = useCallback(async () => {
    const [employees, requests] = await Promise.all([
      apiRequest('/employees'),
      apiRequest('/leaves'),
    ])
    return { employees, requests }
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
      pending: requests.filter((request) => request.status === 'PENDING').length,
      approved: requests.filter((request) => request.status === 'APPROVED').length,
      rejected: requests.filter((request) => request.status === 'REJECTED').length,
    }
  }, [data])

  const pendingRequests = useMemo(() => (data?.requests || [])
    .filter((request) => request.status === 'PENDING')
    .sort((a, b) => a.startDate.localeCompare(b.startDate)), [data])

  async function decide(id, decision, managerComment) {
    setBusyId(id)
    setActionError('')
    try {
      await apiRequest(`/leaves/${id}/${decision}`, {
        method: 'PUT',
        body: { managerComment: managerComment.trim() || null },
      })
      if (!mountedRef.current) return
      await refresh()
    } catch (requestError) {
      if (mountedRef.current) setActionError(requestError.message)
    } finally {
      if (mountedRef.current) setBusyId(null)
    }
  }

  if (loading) return <LoadingState label="Loading team requests..." />
  if (error) return <ErrorState message={error} onRetry={retry} />

  return (
    <div className="dashboard-stack">
      {actionError && <div className="inline-alert" role="alert">{actionError}</div>}
      <section className="manager-metric-grid">
        <article className="manager-metric metric-highlight"><span className="manager-metric-icon"><Icon name="clock" /></span><span className="metric-label">Needs your review</span><strong>{counts.pending}</strong><span className="metric-footnote">Pending requests</span></article>
        <article className="manager-metric"><span className="manager-metric-icon icon-green"><Icon name="people" /></span><span className="metric-label">Team members</span><strong>{data.employees.length}</strong><span className="metric-footnote">Active employee accounts</span></article>
        <article className="manager-metric"><span className="manager-metric-icon icon-blue"><Icon name="check" /></span><span className="metric-label">Approved requests</span><strong>{counts.approved}</strong><span className="metric-footnote">Across your team</span></article>
        <article className="manager-metric"><span className="manager-metric-icon icon-red"><Icon name="x" /></span><span className="metric-label">Rejected requests</span><strong>{counts.rejected}</strong><span className="metric-footnote">Across your team</span></article>
      </section>

      <section className="panel approvals-panel">
        <div className="panel-heading">
          <div><h2>Pending requests</h2><p>Review and respond to leave applications</p></div>
          <span className="count-pill">{pendingRequests.length} awaiting</span>
        </div>
        {pendingRequests.length ? (
          <div className="pending-list">
            {pendingRequests.map((request) => (
              <PendingRequestRow key={request.id} request={request} busy={busyId === request.id} onDecision={decide} />
            ))}
          </div>
        ) : (
          <EmptyState title="All caught up" message="There are no pending leave requests to review." />
        )}
      </section>

      <section className="panel team-preview-panel">
        <div className="panel-heading">
          <div><h2>Employee overview</h2><p>Team members and leave balances</p></div>
          <button className="text-link" onClick={() => onNavigate('/employees')}>View employees <Icon name="arrow" size={15} /></button>
        </div>
        {data.employees.length ? (
          <div className="team-preview-list">
            {data.employees.slice(0, 4).map((employee) => (
              <div className="team-preview-row" key={employee.id}>
                <div className="employee-avatar">{employee.name.split(' ').map((part) => part[0]).slice(0, 2).join('').toUpperCase()}</div>
                <div className="team-preview-name"><strong>{employee.name}</strong><span>{employee.department}</span></div>
                <span className="role-pill">{employee.role.toLowerCase()}</span>
                <div className="mini-balances"><span><b>{employee.annualLeaveBalance}</b> annual</span><span><b>{employee.sickLeaveBalance}</b> sick</span><span><b>{employee.casualLeaveBalance}</b> casual</span></div>
              </div>
            ))}
          </div>
        ) : (
          <EmptyState title="No employees found" message="Employee accounts will appear here when available." />
        )}
      </section>
    </div>
  )
}
