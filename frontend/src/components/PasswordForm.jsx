import { useState } from 'react'
import { focusFirstError } from '../lib/focusFirstError'
import { changePassword } from '../lib/session'
import { useSave } from '../lib/useSave'
import Field from './Field'
import FormActions from './FormActions'

const SHORTEST = 10 // the backend checks this too

// Choosing a new password, either to replace a temporary one or from Settings.
export default function PasswordForm({ email, temporary = false, cancel, onCancel, onSaved }) {
  const [values, setValues] = useState({ current: '', next: '' })
  const [submitted, setSubmitted] = useState(false)
  const { save, failure, editing } = useSave()
  const errors = {}
  if (!values.current) errors.current = temporary ? 'Enter the temporary password.' : 'Enter your current password.'
  if (values.next.length < SHORTEST) errors.next = `Use at least ${SHORTEST} characters.`
  const errorFor = (field) => (submitted && editing ? errors[field] : undefined)
  const bind = (field) => ({ type: 'password', value: values[field], onChange: (event) => setValues((current) => ({ ...current, [field]: event.target.value })) })

  function submit(event) {
    event.preventDefault()
    setSubmitted(true)
    if (Object.keys(errors).length > 0) {
      focusFirstError(event.currentTarget)
      return
    }
    save(() => changePassword(values.current, values.next), 'Password changed', onSaved)
  }

  return (
    <form noValidate onSubmit={submit}>
      <input type="email" autoComplete="username" value={email} readOnly hidden />
      <div className="fields">
        <Field label={temporary ? 'Temporary password' : 'Current password'} error={errorFor('current')} wide>{(props) => <input {...props} {...bind('current')} autoComplete="current-password" />}</Field>
        <Field label="New password" error={errorFor('next')} hint={`At least ${SHORTEST} characters.`} wide>{(props) => <input {...props} {...bind('next')} autoComplete="new-password" />}</Field>
      </div>
      <FormActions save="Save password" cancel={cancel} failure={Object.keys(errors).length === 0 && failure} editing={editing} onCancel={onCancel} />
    </form>
  )
}
