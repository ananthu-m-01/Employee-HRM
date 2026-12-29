import { useState } from 'react'
import { TODAY } from '../data/hrmData'
import { plural } from '../lib/format'
import { checkLeave, UNPAID } from '../lib/leaveRules'
import { focusFirstError } from '../lib/focusFirstError'
import { addRequest, useHrm } from '../lib/store'
import { useRemote } from '../lib/useRemote'
import { useSave } from '../lib/useSave'
import EmployeePicker from './EmployeePicker'
import Field, { Options } from './Field'
import FormActions from './FormActions'
import Modal from './Modal'

// `employee` is who it's for, when that is already known. `own` is for employees, who can
// only ask for themselves.
export default function LeaveForm({ employee: known, from = '', own = false, onClosed }) {
  const { requests, holidays } = useHrm()
  const [values, setValues] = useState({ kind: 'Annual leave', from, to: '', reason: '' })
  const [employee, setEmployee] = useState(known ?? null)
  const [submitted, setSubmitted] = useState(false)
  const { save, failure, editing } = useSave()
  // Leave can run into the next year, and each year has its own days.
  const [first, last] = [values.from || TODAY, values.to || values.from || TODAY].map((day) => day.slice(0, 4))
  const balancesFor = (year) => (employee ? `leaves?employeeId=${employee.id}&year=${year}` : null)
  const { data: firstYear } = useRemote(balancesFor(first), { keep: true })
  const { data: lastYear } = useRemote(last === first ? null : balancesFor(last))
  const years = Object.fromEntries([firstYear, lastYear].filter((found) => found && found.employeeId === employee?.id).map((found) => [found.year, found.balances]))
  // The backend leaves out whichever of paternity and maternity leave doesn't apply.
  const offered = Object.values(years)[0]?.map((balance) => balance.kind) ?? [values.kind]
  const kinds = offered.includes(UNPAID) ? offered : [...offered, UNPAID]
  const { errors, days, calendar, skipped, balances, away } = checkLeave({ ...values, employee }, requests, holidays, years)
  const complete = employee && values.from && values.to
  // Missing fields wait for submit; a problem with what was entered shows straight away.
  const errorFor = (field) => (editing && (submitted || complete) ? errors[field] : undefined)
  const bind = (field) => ({ value: values[field], onChange: (event) => setValues((current) => ({ ...current, [field]: event.target.value })) })

  // The next person may not be offered the type chosen for the last one.
  function pick(next) {
    setEmployee(next)
    setValues((current) => ({ ...current, kind: 'Annual leave' }))
  }

  function submit(event, close) {
    event.preventDefault()
    if (!editing) return
    setSubmitted(true)
    if (Object.keys(errors).length > 0) {
      focusFirstError(event.currentTarget)
      return
    }
    const request = { employeeId: employee.id, kind: values.kind, from: values.from, to: values.to, reason: values.reason.trim() }
    save(() => addRequest(request), own ? 'Leave requested' : `Leave requested for ${employee.name}`, close)
  }

  return (
    <Modal title="Request leave" onClosed={onClosed}>
      {(close) => (
        <form noValidate onSubmit={(event) => submit(event, close)}>
          <div className="fields">
            {!own && (
              <Field label="Employee" error={errorFor('employeeId')}>
                {(props) => (known ? <input {...props} value={known.name} readOnly /> : <EmployeePicker control={props} onPick={pick} />)}
              </Field>
            )}
            <Field label="Type" error={errorFor('kind')} hint={employee ? undefined : 'Choose an employee to see every type.'} wide={own}>{(props) => <select {...props} {...bind('kind')}><Options items={kinds} /></select>}</Field>
            <Field label="First day" error={errorFor('from')}>{(props) => <input type="date" {...props} {...bind('from')} />}</Field>
            <Field label="Last day" error={errorFor('to')}>{(props) => <input type="date" min={values.from || undefined} {...props} {...bind('to')} />}</Field>
            <Field label="Reason (optional)" wide>{(props) => <textarea rows="2" maxLength="200" {...props} {...bind('reason')} />}</Field>
          </div>
          <div className="summary" role="status">
            {complete && Object.keys(errors).length === 0 ? (
              <>
                <p><strong>{plural(days, calendar ? 'day' : 'working day')}</strong>{skipped > 0 && `, not counting ${plural(skipped, 'public holiday')}`}</p>
                {balances.map(({ year, left, after }) => <p key={year}>{year} {values.kind.toLowerCase()}: {left} left now, {after} after this</p>)}
                {away.length > 0 && <p className="summary-warning">Also away from {employee.department}: {away.join(', ')}</p>}
              </>
            ) : <p className="muted">Fill in the dates to see working days and remaining balance.</p>}
          </div>
          <FormActions save="Request leave" failure={Object.keys(errors).length === 0 && failure} editing={editing} onCancel={close} />
        </form>
      )}
    </Modal>
  )
}
