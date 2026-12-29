import Segmented from '../components/Segmented'
import { currentUser } from '../data/hrmData'
import { setTheme, useTheme } from '../lib/theme'

const themes = [{ id: 'system', label: 'System' }, { id: 'light', label: 'Light' }, { id: 'dark', label: 'Dark' }]

export default function Settings() {
  const { choice } = useTheme()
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
            <div><dt>Name</dt><dd>{currentUser.name}</dd></div>
            <div><dt>Email</dt><dd>{currentUser.email}</dd></div>
          </dl>
        </div>
      </section>
    </>
  )
}
