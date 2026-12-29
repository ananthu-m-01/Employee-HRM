import { useState } from 'react'
import { plural } from '../lib/format'
import { checkLeave, leaveKinds } from '../lib/leaveRules'
import { focusFirstError } from '../lib/focusFirstError'
import { addRequest, useHrm } from '../lib/store'
import { notify } from '../lib/toast'
import Field, { Options } from './Field'
import Modal from './Modal'

export default function LeaveForm({ employeeId = '', from = '', onClosed }) {
  const { employees, requests, holidays } = useHrm()
  const [values, setValues] = useState({ employeeId: String(employeeId), kind: 'Annual leave', from, to: '', reason: '' })
  const [submitted, setSubmitted] = useState(false)
  // Once saved, the entry would clash with itself while the form fades out.
  const [done, setDone] = useState(false)
  const employee = employees.find((person) => String(person.id) === values.employeeId)
  const { errors, days, skipped, balances, away } = checkLeave({ ...values, employee }, requests, holidays)
  const complete = employee && values.from && values.to
  // Missing fields wait for submit; a problem with what was entered shows straight away.
  const errorFor = (field) => (!done && (submitted || complete) ? errors[field] : undefined)
  const bind = (field) => ({ value: values[field], onChange: (event) => setValues((current) => ({ ...current, [field]: event.target.value })) })

  function submit(event, close) {
    event.preventDefault()
    if (done) return
    setSubmitted(true)
    if (Object.keys(errors).length > 0) {
      focusFirstError(event.currentTarget)
      return
    }
    const undo = addRequest({ employeeId: employee.id, kind: values.kind, from: values.from, to: values.to, reason: values.reason.trim() })
    setDone(true)
    close(event)
    notify(`Leave requested for ${employee.name}`, undo)
  }

  return (
    <Modal title="Request leave" onClosed={onClosed}>
      {(close) => (
        <form noValidate onSubmit={(event) => submit(event, close)}>
          <div className="fields">
            <Field label="Employee" error={errorFor('employeeId')}>
              {(props) => (
                <select {...props} {...bind('employeeId')}>
                  <option value="" disabled>Choose</option>
                  {[...employees].sort((a, b) => a.name.localeCompare(b.name)).map((person) => <option key={person.id} value={person.id}>{person.name}</option>)}
                </select>
              )}
            </Field>
            <Field label="Type" error={errorFor('kind')}>{(props) => <select {...props} {...bind('kind')}><Options items={leaveKinds} /></select>}</Field>
            <Field label="First day" error={errorFor('from')}>{(props) => <input type="date" {...props} {...bind('from')} />}</Field>
            <Field label="Last day" error={errorFor('to')}>{(props) => <input type="date" min={values.from || undefined} {...props} {...bind('to')} />}</Field>
            <Field label="Reason (optional)" wide>{(props) => <textarea rows="2" maxLength="200" {...props} {...bind('reason')} />}</Field>
          </div>
          <div className="summary" role="status">
            {complete && Object.keys(errors).length === 0 ? (
              <>
                <p><strong>{plural(days, 'working day')}</strong>{skipped > 0 && `, not counting ${plural(skipped, 'public holiday')}`}</p>
                {balances.map(({ year, left, after }) => <p key={year}>{year} annual leave: {left} left now, {after} after this</p>)}
                {away.length > 0 && <p className="summary-warning">Also away from {employee.department}: {away.join(', ')}</p>}
              </>
            ) : <p className="muted">Fill in the dates to see working days and remaining balance.</p>}
          </div>
          <footer className="modal-actions">
            <button type="button" className="button" onClick={close}>Cancel</button>
            <button type="submit" className="button button-primary">Request leave</button>
          </footer>
        </form>
      )}
    </Modal>
  )
}
