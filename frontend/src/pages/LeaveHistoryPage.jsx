import { useCallback, useEffect, useMemo, useRef, useState } from 'react'
import { apiRequest } from '../api/client'
import { ErrorState, LoadingState } from '../components/Feedback'
import { LeaveTable } from '../components/LeaveTable'

const statuses = ['PENDING', 'APPROVED', 'REJECTED', 'CANCELLED']
const leaveTypes = ['ANNUAL', 'SICK', 'CASUAL']

export default function LeaveHistoryPage() {
  const [requests, setRequests] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [statusFilter, setStatusFilter] = useState('ALL')
  const [typeFilter, setTypeFilter] = useState('ALL')
  const mountedRef = useRef(false)

  const fetchRequests = useCallback(() => apiRequest('/leaves/mine'), [])

  const refresh = useCallback(async () => {
    try {
      const result = await fetchRequests()
      if (!mountedRef.current) return
      setRequests(result)
      setError('')
    } catch (requestError) {
      if (mountedRef.current) setError(requestError.message)
    } finally {
      if (mountedRef.current) setLoading(false)
    }
  }, [fetchRequests])

  const retry = useCallback(() => {
    setLoading(true)
    setError('')
    void refresh()
  }, [refresh])

  useEffect(() => {
    let ignore = false
    mountedRef.current = true

    async function fetchInitialRequests() {
      try {
        const result = await fetchRequests()
        if (!ignore) {
          setRequests(result)
          setError('')
        }
      } catch (requestError) {
        if (!ignore) setError(requestError.message)
      } finally {
        if (!ignore) setLoading(false)
      }
    }

    void fetchInitialRequests()
    return () => {
      ignore = true
      mountedRef.current = false
    }
  }, [fetchRequests])

  const filteredRequests = useMemo(() => requests
    .filter((request) => statusFilter === 'ALL' || request.status === statusFilter)
    .filter((request) => typeFilter === 'ALL' || request.leaveType === typeFilter)
    .sort((a, b) => b.startDate.localeCompare(a.startDate)), [requests, statusFilter, typeFilter])

  if (loading) return <LoadingState label="Loading your leave history..." />
  if (error) return <ErrorState message={error} onRetry={retry} />

  return (
    <section className="panel history-panel">
      <div className="panel-heading history-heading">
        <div><h2>All requests</h2><p>{filteredRequests.length} {filteredRequests.length === 1 ? 'request' : 'requests'} shown</p></div>
        <div className="filter-group">
          <label><span className="sr-only">Filter by status</span><select value={statusFilter} onChange={(event) => setStatusFilter(event.target.value)}><option value="ALL">All statuses</option>{statuses.map((status) => <option key={status} value={status}>{status[0]}{status.slice(1).toLowerCase()}</option>)}</select></label>
          <label><span className="sr-only">Filter by leave type</span><select value={typeFilter} onChange={(event) => setTypeFilter(event.target.value)}><option value="ALL">All leave types</option>{leaveTypes.map((type) => <option key={type} value={type}>{type[0]}{type.slice(1).toLowerCase()}</option>)}</select></label>
        </div>
      </div>
      <LeaveTable
        requests={filteredRequests}
        showComment
        emptyTitle={requests.length ? 'No matching requests' : 'No leave requests yet'}
        emptyMessage={requests.length ? 'Try adjusting the filters to see more requests.' : 'Your leave requests will appear here once submitted.'}
      />
    </section>
  )
}
