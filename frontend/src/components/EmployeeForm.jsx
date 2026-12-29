import { useState } from 'react'
import { contractTypes, departments, emailFor, leads, TODAY, workingFormats } from '../data/hrmData'
import { focusFirstError } from '../lib/focusFirstError'
import { useSession } from '../lib/session'
import { addEmployee, updateEmployee } from '../lib/store'
import { useSave } from '../lib/useSave'
import Field, { Options } from './Field'
import FormActions from './FormActions'
import Modal from './Modal'

const blank = {
  name: '', title: '', email: '', department: '', lead: '', location: '', type: 'Probation', format: 'Office',
  status: 'Onboarding', start: TODAY, salary: '', leaveTaken: 0, birthday: '', gender: '',
}

// Whether the email is already taken is checked by the backend when saving.
function check(values) {
  const errors = {}
  const required = {
    name: 'Enter their name.', title: 'Enter a job title.', email: 'Enter a work email.', department: 'Choose a department.',
    lead: 'Choose a lead.', location: 'Enter a location.', start: 'Choose a start date.', salary: 'Enter their monthly pay.', gender: 'Choose a gender.',
  }
  for (const [field, message] of Object.entries(required)) if (!String(values[field]).trim()) errors[field] = message
  const email = values.email.trim().toLowerCase()
  if (!errors.email && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) errors.email = 'Enter an email like name@example.com.'
  if (!errors.salary && !(Number(values.salary) > 0)) errors.salary = 'Enter an amount above zero.'
  if (!errors.start && values.lastDay && values.start > values.lastDay) errors.start = 'This is after their last working day.'
  if (values.birthday && values.start && values.birthday >= values.start) errors.birthday = 'This must be before their start date.'
  return errors
}

// Adds someone, or edits them when `employee` is given.
export default function EmployeeForm({ employee, onClosed }) {
  const { country } = useSession().account // set for HR who only cover one
  const [values, setValues] = useState(employee ? { ...employee, birthday: employee.birthday ?? '', gender: employee.gender ?? '' } : blank)
  const [emailEdited, setEmailEdited] = useState(Boolean(employee))
  const [touched, setTouched] = useState({})
  const [submitted, setSubmitted] = useState(false)
  const { save, failure, editing } = useSave()
  const errors = check(values)

  function change(field, value) {
    setValues((current) => ({
      ...current,
      [field]: value,
      ...(field === 'name' && !emailEdited ? { email: value.trim() ? emailFor(value) : '' } : {}),
    }))
    if (field === 'email') setEmailEdited(true)
  }

  // Shared wiring for every control: value, change, and showing its error after leaving it.
  const bind = (field) => ({
    value: values[field],
    onChange: (event) => change(field, event.target.value),
    onBlur: () => setTouched((current) => ({ ...current, [field]: true })),
  })
  const errorFor = (field) => (editing && (submitted || touched[field]) ? errors[field] : undefined)

  function submit(event, close) {
    event.preventDefault()
    if (!editing) return
    setSubmitted(true)
    if (Object.keys(errors).length > 0) {
      focusFirstError(event.currentTarget)
      return
    }
    const saved = { ...values, salary: Number(values.salary) }
    for (const field of ['name', 'title', 'email', 'location']) saved[field] = saved[field].trim()
    save(
      () => (employee ? updateEmployee(employee, saved) : addEmployee(saved)),
      employee ? `${saved.name}’s details saved` : `${saved.name} added`,
      close,
    )
  }

  return (
    <Modal title={employee ? 'Edit employee' : 'Add employee'} onClosed={onClosed}>
      {(close) => (
        <form noValidate onSubmit={(event) => submit(event, close)}>
          <div className="fields">
            <Field label="Full name" error={errorFor('name')}>{(props) => <input {...props} {...bind('name')} autoComplete="off" />}</Field>
            <Field label="Job title" error={errorFor('title')}>{(props) => <input {...props} {...bind('title')} autoComplete="off" />}</Field>
            <Field label="Work email" error={errorFor('email')}>{(props) => <input type="email" {...props} {...bind('email')} autoComplete="off" />}</Field>
            <Field label="Location" error={errorFor('location')} hint={country && `End with “, ${country}”.`}>{(props) => <input {...props} {...bind('location')} placeholder={`City, ${country ?? 'Country'}`} autoComplete="off" />}</Field>
            <Field label="Department" error={errorFor('department')}>
              {(props) => <select {...props} {...bind('department')}><option value="" disabled>Choose</option><Options items={departments} /></select>}
            </Field>
            <Field label="Lead" error={errorFor('lead')}>
              {(props) => <select {...props} {...bind('lead')}><option value="" disabled>Choose</option><Options items={leads} /></select>}
            </Field>
            <Field label="Contract">{(props) => <select {...props} {...bind('type')}><Options items={contractTypes} /></select>}</Field>
            <Field label="Working format">{(props) => <select {...props} {...bind('format')}><Options items={workingFormats} /></select>}</Field>
            <Field label="Start date" error={errorFor('start')}>{(props) => <input type="date" {...props} {...bind('start')} />}</Field>
            <Field label="Monthly pay (USD)" error={errorFor('salary')}>{(props) => <input type="number" inputMode="decimal" min="1" step="any" {...props} {...bind('salary')} />}</Field>
            <Field label="Gender" error={errorFor('gender')} hint="Decides between paternity and maternity leave.">
              {(props) => <select {...props} {...bind('gender')}><option value="" disabled>Choose</option><Options items={['Male', 'Female']} /></select>}
            </Field>
            <Field label="Date of birth (optional)" error={errorFor('birthday')} hint="The calendar shows the day, never their age.">{(props) => <input type="date" {...props} {...bind('birthday')} />}</Field>
            {employee && employee.status !== 'Offboarding' && (
              <Field label="Status">{(props) => <select {...props} {...bind('status')}><Options items={['Onboarding', 'Active']} /></select>}</Field>
            )}
          </div>
          <FormActions save={employee ? 'Save changes' : 'Add employee'} failure={Object.keys(errors).length === 0 && failure} editing={editing} onCancel={close} />
        </form>
      )}
    </Modal>
  )
}
