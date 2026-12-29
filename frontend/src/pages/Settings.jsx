import { useState } from 'react'
import Modal from '../components/Modal'
import PasswordForm from '../components/PasswordForm'
import Segmented from '../components/Segmented'
import { useSession } from '../lib/session'
import { setTheme, useTheme } from '../lib/theme'

const themes = [{ id: 'system', label: 'System' }, { id: 'light', label: 'Light' }, { id: 'dark', label: 'Dark' }]

export default function Settings() {
  const { choice } = useTheme()
  const { account } = useSession()
  const [changing, setChanging] = useState(false)
  return (
    <>
      <header className="page-header"><h1>Settings</h1></header>
      <section className="card">
        <div className="setting">
          <div>
            <h2>Appearance</h2>
            <p className="muted">System follows your device’s light or dark mode.</p>
          </div>
          <Segmented label="Appearance" options={themes} value={choice} onChange={setTheme} />
        </div>
      </section>
      <section className="card">
        <div className="setting">
          <h2>Account</h2>
          <dl className="details">
            <div><dt>Name</dt><dd>{account.name}</dd></div>
            <div><dt>Email</dt><dd>{account.email}</dd></div>
            <div><dt>Access</dt><dd>{account.role === 'HR' ? `HR, ${account.country ?? 'all countries'}` : 'Employee'}</dd></div>
          </dl>
        </div>
        <div className="setting">
          <div>
            <h2>Password</h2>
            <p className="muted">Changing it signs you out on your other devices.</p>
          </div>
          <button type="button" className="button" onClick={() => setChanging(true)}>Change password</button>
        </div>
      </section>
      {changing && (
        <Modal title="Change password" onClosed={() => setChanging(false)}>
          {(close) => <PasswordForm email={account.email} onCancel={close} onSaved={close} />}
        </Modal>
      )}
    </>
  )
}
