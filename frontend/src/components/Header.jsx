import { signOut } from '../lib/session'
import { toggleTheme, useTheme } from '../lib/theme'
import { notifyFailure } from '../lib/toast'
import Icon from './Icon'
import Notifications from './Notifications'

export default function Header({ notifications }) {
  const next = useTheme().theme === 'dark' ? 'light' : 'dark'
  return (
    <header className="topbar">
      <a className="brand" href="#/overview">
        <svg width="28" height="28" viewBox="0 0 28 28" aria-hidden="true">
          <defs><linearGradient id="brand" x1="0" y1="0" x2="1" y2="1"><stop stopColor="#9b86ff" /><stop offset="1" stopColor="#5a3ee6" /></linearGradient></defs>
          <circle cx="14" cy="14" r="14" fill="url(#brand)" /><path d="M14 7l7 7-7 7-7-7z" fill="#fff" />
        </svg>
        Employee HRM
      </a>
      <div className="tools">
        <button type="button" className="icon-button" aria-label={`Switch to ${next} mode`} title={`Switch to ${next} mode`} onClick={toggleTheme}>
          <Icon name={next === 'dark' ? 'moon' : 'sun'} />
        </button>
        <Notifications items={notifications} />
        <a className="icon-button mobile-only" href="#/settings" aria-label="Settings"><Icon name="settings" /></a>
        <button type="button" className="icon-button" aria-label="Sign out" title="Sign out" onClick={() => signOut().catch((error) => notifyFailure(error.message))}><Icon name="exit" /></button>
      </div>
    </header>
  )
}
