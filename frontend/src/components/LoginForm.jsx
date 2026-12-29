import { useEffect, useState } from 'react'
import { api } from '../lib/api'
import { longDate } from '../lib/format'
import { useSession } from '../lib/session'
import { notify } from '../lib/toast'
import { useSave } from '../lib/useSave'
import Field from './Field'
import FormActions from './FormActions'
import Modal from './Modal'

const roles = [
  { id: 'EMPLOYEE', label: 'Employee: their own profile, pay and leave' },
  { id: 'HR', label: 'HR: everyone’s records in every country, pay and logins' },
]

// Shown once, straight after it is made. The backend can't show it again.
function TemporaryPassword({ name, created, close }) {
  async function copy() {
    try {
      await navigator.clipboard.writeText(created.password)
      notify('Password copied')
    } catch {
      document.getElementById('temporary-password').select()
    }
  }
  return (
    <>
      <p>Give this to {name}. They sign in with {created.email} and then choose their own password.</p>
      <div className="fields">
        <Field label="Temporary password" hint="You won’t be able to see it again after closing this." wide>
          {(props) => <input {...props} id="temporary-password" className="code" readOnly value={created.password} onFocus={(event) => event.target.select()} />}
        </Field>
      </div>
      <footer className="modal-actions">
        <button type="button" className="button" onClick={copy}>Copy</button>
        <button type="button" className="button button-primary" onClick={close}>Done</button>
      </footer>
    </>
  )
}

// HR gives an employee a login, replaces its password, or takes it away.
export default function LoginForm({ employee, onClosed }) {
  const { account } = useSession()
  const [login, setLogin] = useState(null)
  const [problem, setProblem] = useState('')
  const [role, setRole] = useState('EMPLOYEE')
  const [created, setCreated] = useState(null)
  const [working, setWorking] = useState(false)
  const { save, failure, editing } = useSave()
  const path = `employees/${employee.id}/login`
  const own = account.employeeId === employee.id
  // HR for one country can't give out, or take over, access to every country.
  const allowed = account.country ? roles.filter(({ id }) => id !== 'HR') : roles
  const beyond = Boolean(account.country) && login?.role === 'HR'

  useEffect(() => {
    api(path).then((found) => {
      setLogin(found)
      if (found.role) setRole(found.role)
    }, (error) => setProblem(error.message))
  }, [path])

  async function create(event) {
    event.preventDefault()
    if (working || !editing) return
    setWorking(true)
    setProblem('')
    try {
      setCreated(await api(path, 'POST', { role }))
    } catch (error) {
      setProblem(error.message)
    }
    setWorking(false)
  }

  const remove = (close) => save(async () => { await api(path, 'DELETE') }, `${employee.name} can no longer sign in`, close)

  return (
    <Modal title={`Login for ${employee.name}`} onClosed={onClosed}>
      {(close) => created ? <TemporaryPassword name={employee.name} created={created} close={close} /> : own || beyond || !login ? (
        <>
          <p className={problem ? 'field-error' : 'muted'} role="status">{own ? 'This is your own login. You can change your password in Settings.' : beyond ? `${employee.name} has HR access, so only HR for all countries can change their login.` : problem || 'Checking…'}</p>
          <footer className="modal-actions"><button type="button" className="button" onClick={close}>Close</button></footer>
        </>
      ) : login.ended ? (
        <>
          <p>
            {employee.name}’s last working day was {longDate(employee.lastDay)}, so {login.role ? 'their login no longer works' : 'they can’t have a login'}.
            {' '}Their records stay as they are.
          </p>
          {failure && <p className="field-error form-failure" role="alert">{failure}</p>}
          <footer className="modal-actions">
            {login.role && <button type="button" className="button modal-remove" onClick={() => remove(close)}>Remove login</button>}
            <button type="button" className="button" onClick={close}>Close</button>
          </footer>
        </>
      ) : (
        <form onSubmit={create}>
          <p className="muted">
            {!login.role ? `${employee.name} can’t sign in yet.`
              : login.temporaryPassword ? `${employee.name} has a temporary password and hasn’t signed in with it yet.`
                : `${employee.name} can sign in with ${employee.email}.`}
          </p>
          <div className="fields">
            <Field label="Access" hint={login.role ? 'A new password signs them out everywhere, and changes their access to this.' : undefined} wide>
              {(props) => (
                <select {...props} value={role} onChange={(event) => setRole(event.target.value)}>
                  {allowed.map(({ id, label }) => <option key={id} value={id}>{label}</option>)}
                </select>
              )}
            </Field>
          </div>
          <FormActions save={login.role ? 'New password' : 'Create login'} failure={problem || failure} editing={editing && !working} onCancel={close}>
            {login.role && <button type="button" className="button modal-remove" onClick={() => remove(close)}>Remove login</button>}
          </FormActions>
        </form>
      )}
    </Modal>
  )
}
