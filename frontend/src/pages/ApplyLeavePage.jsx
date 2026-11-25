import { useState } from 'react'
import { apiRequest } from '../api/client'
import { useAuth } from '../auth/useAuth'
import Icon from '../components/Icon'

const leaveTypes = ['ANNUAL', 'SICK', 'CASUAL']

export default function ApplyLeavePage({ onNavigate }) {
  const { session } = useAuth()
  const [form, setForm] = useState({
    leaveType: 'ANNUAL',
    startDate: '',
    endDate: '',
    reason: '',
  })
  const [error, setError] = useState('')
  const [success, setSuccess] = useState(null)
  const [submitting, setSubmitting] = useState(false)

  function updateField(event) {
    const { name, value } = event.target
    setForm((current) => ({ ...current, [name]: value }))
    setError('')
    setSuccess(null)
  }

  async function submitRequest(event) {
    event.preventDefault()
    setError('')

    if (form.startDate > form.endDate) {
      setError('The end date must be on or after the start date.')
      return
    }
    if (!form.reason.trim()) {
      setError('Please add a short reason for your request.')
      return
    }

    setSubmitting(true)
    try {
      const result = await apiRequest('/leaves', {
        method: 'POST',
        body: {
          employeeId: session.employeeId,
          leaveType: form.leaveType,
          startDate: form.startDate,
          endDate: form.endDate,
          reason: form.reason.trim(),
        },
      })
      setSuccess(result)
      setForm({ leaveType: 'ANNUAL', startDate: '', endDate: '', reason: '' })
    } catch (requestError) {
      setError(requestError.message)
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <div className="form-layout">
      <section className="panel form-panel">
        <div className="form-intro">
          <span className="form-icon"><Icon name="calendar" size={21} /></span>
          <div><h2>Request time away</h2><p>Share the details below. Your manager will review the request.</p></div>
        </div>

        {error && <div className="inline-alert" role="alert">{error}</div>}
        {success && (
          <div className="success-panel" role="status">
            <span className="success-check"><Icon name="check" size={18} /></span>
            <div><strong>Request submitted</strong><p>Your {success.leaveType.toLowerCase()} leave request is now pending review.</p></div>
            <button type="button" className="text-link" onClick={() => onNavigate('/history')}>View history <Icon name="arrow" size={15} /></button>
          </div>
        )}

        <form className="leave-form" onSubmit={submitRequest}>
          <label className="field">
            <span>Leave type <b>*</b></span>
            <select name="leaveType" value={form.leaveType} onChange={updateField} required>
              {leaveTypes.map((type) => <option value={type} key={type}>{type[0]}{type.slice(1).toLowerCase()} leave</option>)}
            </select>
          </label>

          <div className="field-row">
            <label className="field">
              <span>Start date <b>*</b></span>
              <input type="date" name="startDate" value={form.startDate} onChange={updateField} required />
            </label>
            <label className="field">
              <span>End date <b>*</b></span>
              <input type="date" name="endDate" value={form.endDate} onChange={updateField} min={form.startDate || undefined} required />
            </label>
          </div>

          <label className="field">
            <span>Reason <b>*</b></span>
            <textarea name="reason" value={form.reason} onChange={updateField} maxLength={500} rows={5} placeholder="Add a brief note for your manager..." required />
            <small className="field-hint">{form.reason.length}/500 characters</small>
          </label>

          <div className="form-note"><Icon name="clock" size={17} /><span>Requests are submitted as pending. Your balance changes only after approval.</span></div>
          <div className="form-actions">
            <button type="button" className="button button-secondary" onClick={() => setForm({ leaveType: 'ANNUAL', startDate: '', endDate: '', reason: '' })}>Clear form</button>
            <button type="submit" className="button button-primary" disabled={submitting}>
              {submitting ? <><span className="button-spinner" />Submitting...</> : <>Submit request <Icon name="arrow" size={17} /></>}
            </button>
          </div>
        </form>
      </section>
      <aside className="form-aside">
        <div className="aside-tip">
          <span className="aside-tip-icon"><Icon name="leaf" size={20} /></span>
          <h3>A little planning goes a long way</h3>
          <p>Submitting requests early gives your manager more time to plan team coverage.</p>
        </div>
        <div className="aside-detail"><strong>Inclusive dates</strong><p>Both your start and end dates count toward the requested leave days.</p></div>
        <div className="aside-detail"><strong>Need to change plans?</strong><p>Contact your manager if a request needs an update after submission.</p></div>
      </aside>
    </div>
  )
}
