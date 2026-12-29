import { useState } from 'react'
import Field from '../components/Field'
import FormActions from '../components/FormActions'
import { focusFirstError } from '../lib/focusFirstError'
import { signIn } from '../lib/session'
import { useSave } from '../lib/useSave'

export default function SignIn({ message }) {
  const [values, setValues] = useState({ email: '', password: '' })
  const [submitted, setSubmitted] = useState(false)
  const { save, failure, editing } = useSave()
  const errors = {}
  if (!values.email.trim()) errors.email = 'Enter your work email.'
  if (!values.password) errors.password = 'Enter your password.'
  const errorFor = (field) => (submitted ? errors[field] : undefined)
  const bind = (field) => ({ value: values[field], onChange: (event) => setValues((current) => ({ ...current, [field]: event.target.value })) })

  function submit(event) {
    event.preventDefault()
    setSubmitted(true)
    if (Object.keys(errors).length > 0) {
      focusFirstError(event.currentTarget)
      return
    }
    save(() => signIn(values.email, values.password))
  }

  return (
    <section className="card door">
      <h1>Sign in</h1>
      <p className="muted">{message ?? 'Use your work email. HR can give you a login or a new password.'}</p>
      <form noValidate onSubmit={submit}>
        <div className="fields">
          <Field label="Work email" error={errorFor('email')} wide>{(props) => <input type="email" {...props} {...bind('email')} autoComplete="username" />}</Field>
          <Field label="Password" error={errorFor('password')} wide>{(props) => <input type="password" {...props} {...bind('password')} autoComplete="current-password" />}</Field>
        </div>
        <FormActions save="Sign in" saving="Signing in…" failure={Object.keys(errors).length === 0 && failure} editing={editing} />
      </form>
    </section>
  )
}
