import { EmptyState, StatusBadge } from './Feedback'
import { formatDate } from '../utils/date'

export function LeaveTable({ requests, showComment = false, emptyTitle, emptyMessage }) {
  if (!requests.length) {
    return (
      <EmptyState
        title={emptyTitle || 'No leave requests yet'}
        message={emptyMessage || 'Your leave requests will appear here once submitted.'}
      />
    )
  }

  return (
    <div className="table-scroll">
      <table className="data-table">
        <thead>
          <tr>
            <th>Leave type</th>
            <th>Dates</th>
            <th>Days</th>
            <th>Status</th>
            {showComment && <th>Manager comment</th>}
          </tr>
        </thead>
        <tbody>
          {requests.map((request) => (
            <tr key={request.id}>
              <td>
                <span className={`leave-type-mark leave-type-${request.leaveType.toLowerCase()}`} />
                <span className="table-primary">{request.leaveType.toLowerCase().replace(/^\w/, (letter) => letter.toUpperCase())}</span>
                <span className="table-secondary table-reason">{request.reason}</span>
              </td>
              <td>
                <span className="table-primary">{formatDate(request.startDate)}</span>
                <span className="table-secondary">to {formatDate(request.endDate)}</span>
              </td>
              <td><span className="day-count">{request.totalDays}</span></td>
              <td><StatusBadge status={request.status} /></td>
              {showComment && <td className="comment-cell">{request.managerComment || 'No comment yet'}</td>}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  )
}
