import { useCallback, useEffect, useRef, useState } from 'react'
import { apiRequest } from '../api/client'
import { ErrorState, LoadingState } from '../components/Feedback'

export default function EmployeesPage() {
  const [employees, setEmployees] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const mountedRef = useRef(false)

  const fetchEmployees = useCallback(() => apiRequest('/employees'), [])

  const refresh = useCallback(async () => {
    try {
      const result = await fetchEmployees()
      if (!mountedRef.current) return
      setEmployees(result)
      setError('')
    } catch (requestError) {
      if (mountedRef.current) setError(requestError.message)
    } finally {
      if (mountedRef.current) setLoading(false)
    }
  }, [fetchEmployees])

  const retry = useCallback(() => {
    setLoading(true)
    setError('')
    void refresh()
  }, [refresh])

  useEffect(() => {
    let ignore = false
    mountedRef.current = true

    async function fetchInitialEmployees() {
      try {
        const result = await fetchEmployees()
        if (!ignore) {
          setEmployees(result)
          setError('')
        }
      } catch (requestError) {
        if (!ignore) setError(requestError.message)
      } finally {
        if (!ignore) setLoading(false)
      }
    }

    void fetchInitialEmployees()
    return () => {
      ignore = true
      mountedRef.current = false
    }
  }, [fetchEmployees])

  if (loading) return <LoadingState label="Loading employees..." />
  if (error) return <ErrorState message={error} onRetry={retry} />

  return (
    <section className="panel employees-panel">
      <div className="panel-heading">
        <div><h2>Employee directory</h2><p>{employees.length} {employees.length === 1 ? 'team member' : 'team members'}</p></div>
      </div>
      {employees.length ? (
        <div className="table-scroll">
          <table className="data-table employee-table">
            <thead>
              <tr><th>Employee</th><th>Department</th><th>Role</th><th>Annual</th><th>Sick</th><th>Casual</th></tr>
            </thead>
            <tbody>
              {employees.map((employee) => (
                <tr key={employee.id}>
                  <td>
                    <span className="employee-cell">
                      <span className="employee-avatar">{employee.name.split(' ').map((part) => part[0]).slice(0, 2).join('').toUpperCase()}</span>
                      <span><strong>{employee.name}</strong><small>{employee.email}</small></span>
                    </span>
                  </td>
                  <td>{employee.department}</td>
                  <td><span className={`role-pill role-${employee.role.toLowerCase()}`}>{employee.role.toLowerCase()}</span></td>
                  <td><span className="balance-number">{employee.annualLeaveBalance}</span><small className="balance-unit">days</small></td>
                  <td><span className="balance-number">{employee.sickLeaveBalance}</span><small className="balance-unit">days</small></td>
                  <td><span className="balance-number">{employee.casualLeaveBalance}</span><small className="balance-unit">days</small></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      ) : (
        <div className="empty-state"><strong>No employees found</strong><p>Employee accounts will appear here when available.</p></div>
      )}
    </section>
  )
}
