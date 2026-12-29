import { useState } from 'react'
import { countries } from '../data/holidays'
import { focusFirstError } from '../lib/focusFirstError'
import { addHoliday, removeHoliday, updateHoliday, useHrm } from '../lib/store'
import { useSave } from '../lib/useSave'
import Field, { Options } from './Field'
import FormActions from './FormActions'
import Modal from './Modal'

function check(values, others) {
  const errors = {}
  const name = values.name.trim().toLowerCase()
  if (!name) errors.name = 'Enter the holiday’s name.'
  if (!values.date) errors.date = 'Choose a date.'
  if (name && others.some((other) => other.name.toLowerCase() === name && other.date === values.date && other.country === values.country)) {
    errors.name = 'This holiday is already on that date.'
  }
  return errors
}

// Adds a holiday on `date`, or edits one when `holiday` is given.
export default function HolidayForm({ holiday, date, onClosed }) {
  const { holidays } = useHrm()
  const [values, setValues] = useState(holiday ?? { name: '', date, yearly: false, country: '' })
  const [submitted, setSubmitted] = useState(false)
  const { save, failure, editing } = useSave()
  const errors = check(values, holidays.filter((other) => other.id !== holiday?.id))
  const errorFor = (field) => (submitted && editing ? errors[field] : undefined)
  const change = (field, value) => setValues((current) => ({ ...current, [field]: value }))
  const bind = (field) => ({ value: values[field], onChange: (event) => change(field, event.target.value) })

  function submit(event, close) {
    event.preventDefault()
    if (!editing) return
    setSubmitted(true)
    if (Object.keys(errors).length > 0) {
      focusFirstError(event.currentTarget)
      return
    }
    const saved = { ...values, name: values.name.trim() }
    save(
      () => (holiday ? updateHoliday(holiday.id, saved) : addHoliday(saved)),
      holiday ? `${saved.name} saved` : `${saved.name} added`,
      close,
    )
  }

  return (
    <Modal title={holiday ? 'Edit holiday' : 'Add holiday'} onClosed={onClosed}>
      {(close) => (
        <form noValidate onSubmit={(event) => submit(event, close)}>
          <div className="fields">
            <Field label="Name" error={errorFor('name')} wide>{(props) => <input {...props} {...bind('name')} maxLength="60" autoComplete="off" />}</Field>
            <Field label="Date" error={errorFor('date')}>{(props) => <input type="date" {...props} {...bind('date')} />}</Field>
            <Field label="Where" hint="Nobody uses leave on this day, wherever it’s set.">
              {(props) => <select {...props} {...bind('country')}><option value="">Everywhere</option><Options items={countries} /></select>}
            </Field>
            <label className="check field-wide">
              <input type="checkbox" checked={values.yearly} onChange={(event) => change('yearly', event.target.checked)} />
              <span>Same date every year<span className="muted">Leave this off for holidays that move, such as Easter, Eid or Diwali.</span></span>
            </label>
          </div>
          <FormActions save={holiday ? 'Save changes' : 'Add holiday'} failure={Object.keys(errors).length === 0 && failure} editing={editing} onCancel={close}>
            {holiday && <button type="button" className="button modal-remove" onClick={() => save(() => removeHoliday(holiday.id), `${holiday.name} removed`, close)}>Remove</button>}
          </FormActions>
        </form>
      )}
    </Modal>
  )
}
