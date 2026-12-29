import { useState } from 'react'
import { plural } from '../lib/format'
import { focusFirstError } from '../lib/focusFirstError'
import { setCompOff } from '../lib/store'
import { useSave } from '../lib/useSave'
import Field from './Field'
import FormActions from './FormActions'
import Modal from './Modal'

// HR sets how many days of comp off someone has for a year.
export default function CompOffForm({ employee, balance, onClosed }) {
  const [value, setValue] = useState(String(balance.total))
  const [submitted, setSubmitted] = useState(false)
  const { save, failure, editing } = useSave()
  const booked = balance.taken + balance.waiting
  const days = Number(value)
  const problem = value.trim() === '' || !Number.isInteger(days) || days < 0 || days > 366 ? 'Enter a whole number from 0 to 366.'
    : days < booked ? `They’ve already used or asked for ${plural(booked, 'day')}.` : undefined

  function submit(event, close) {
    event.preventDefault()
    if (!editing) return
    setSubmitted(true)
    if (problem) {
      focusFirstError(event.currentTarget)
      return
    }
    save(() => setCompOff(employee.id, balance.year, days, balance.total), `${employee.name} has ${plural(days, 'day')} of comp off`, close)
  }

  return (
    <Modal title={`Comp off for ${employee.name}`} onClosed={onClosed}>
      {(close) => (
        <form noValidate onSubmit={(event) => submit(event, close)}>
          <div className="fields">
            <Field label={`Days in ${balance.year}`} error={submitted && editing ? problem : undefined} wide>
              {(props) => <input type="number" inputMode="numeric" min="0" max="366" step="1" {...props} value={value} onChange={(event) => setValue(event.target.value)} />}
            </Field>
          </div>
          <FormActions save="Save" failure={!problem && failure} editing={editing} onCancel={close} />
        </form>
      )}
    </Modal>
  )
}
