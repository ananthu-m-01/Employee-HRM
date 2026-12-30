import { lazy, Suspense, useEffect } from 'react'
import './App.css'
import Header from './components/Header'
import LoadFailed from './components/LoadFailed'
import PasswordForm from './components/PasswordForm'
import Sidebar from './components/Sidebar'
import Skeleton from './components/Skeleton'
import Toaster from './components/Toaster'
import { TODAY } from './data/hrmData'
import { plural } from './lib/format'
import { toReview } from './lib/leaveRules'
import { useRoute } from './lib/router'
import { signOut, start, useSession } from './lib/session'
import { load as loadData, useHrm, useLoading } from './lib/store'
import MyCalendar from './pages/MyCalendar'
import MyLeave from './pages/MyLeave'
import MyProfile from './pages/MyProfile'
import Overview from './pages/Overview'
import SignIn from './pages/SignIn'

const load = {
  employees: () => import('./pages/Employees'),
  'hr-team': () => import('./pages/HrTeam'),
  attendance: () => import('./pages/Attendance'),
  leave: () => import('./pages/Leave'),
  calendar: () => import('./pages/Calendar'),
  payroll: () => import('./pages/Payroll'),
  reports: () => import('./pages/Reports'),
  ask: () => import('./pages/Ask'),
  settings: () => import('./pages/Settings'),
}

// Phones have room for four tabs; pages marked `more` sit behind a More button there.
const hrPages = [
  { id: 'overview', label: 'Overview', Page: Overview },
  { id: 'employees', label: 'Employees', Page: lazy(load.employees) },
  { id: 'hr-team', label: 'HR team', Page: lazy(load['hr-team']), more: true },
  { id: 'attendance', label: 'Attendance', Page: lazy(load.attendance), more: true },
  { id: 'leave', label: 'Leave', Page: lazy(load.leave) },
  { id: 'calendar', label: 'Calendar', Page: lazy(load.calendar) },
  { id: 'payroll', label: 'Payroll', Page: lazy(load.payroll), more: true },
  { id: 'reports', label: 'Reports', Page: lazy(load.reports), more: true },
  { id: 'ask', label: 'Ask', Page: lazy(load.ask), more: true },
  { id: 'settings', label: 'Settings', Page: lazy(load.settings) },
]
const employeePages = [
  { id: 'profile', label: 'My profile', Page: MyProfile },
  { id: 'leave', label: 'Leave', Page: MyLeave },
  { id: 'calendar', label: 'Calendar', Page: MyCalendar },
  hrPages.at(-1),
]

const Backdrop = () => <div className="backdrop" aria-hidden="true"><i /><i /><i /></div>

function Workspace({ account }) {
  const isHr = account.role === 'HR'
  // HR for one country (`account.country`) doesn't cover the whole team.
  const pages = !isHr ? employeePages : account.country ? hrPages.filter((page) => page.id !== 'hr-team') : hrPages
  const route = useRoute(pages.map((page) => page.id))
  const { summary, requests } = useHrm()
  const { status, message } = useLoading()
  const { Page, label } = pages.find((page) => page.id === route)
  const pending = toReview(requests, account).length
  useEffect(() => {
    document.title = `${label} · Employee HRM`
  }, [label])

  const notifications = !isHr ? [] : [
    ...(pending > 0 ? [{ text: `${plural(pending, 'leave request')} to review`, href: '#/leave' }] : []),
    ...(TODAY.startsWith('2026-12') ? [{ text: 'December payroll is ready', href: '#/payroll' }] : []), // sample payroll ends there
    ...(summary?.newcomer ? [{ text: `${summary.newcomer} started onboarding`, href: '#/employees' }] : []),
  ]

  return (
    <div className="app">
      <Backdrop />
      <Header notifications={notifications} />
      <Sidebar
        pages={pages}
        route={route}
        account={account}
        counts={{ leave: isHr ? pending : 0 }}
        onPreload={(id) => load[id]?.()}
      />
      <main tabIndex={-1}>
        {status === 'failed' ? <LoadFailed message={message} onRetry={() => loadData()} /> : status === 'loading' ? <Skeleton /> : (
          <Suspense fallback={<Skeleton />}>
            <Page />
          </Suspense>
        )}
      </main>
      <Toaster />
    </div>
  )
}

// Everything before the app itself: checking who you are, signing in, and replacing a temporary password.
export default function App() {
  const { status, account, message } = useSession()
  const ready = status === 'signed-in' && !account.temporaryPassword

  useEffect(() => {
    if (!ready) document.title = 'Employee HRM'
  }, [ready])

  if (ready) return <Workspace key={account.id} account={account} />
  return (
    <main className="doorway">
      <Backdrop />
      {status === 'failed' && <LoadFailed message={message} onRetry={start} />}
      {status === 'signed-out' && <SignIn message={message} />}
      {status === 'signed-in' && (
        <section className="card door">
          <h1>Choose your password</h1>
          <p className="muted">Hello {account.name.split(' ')[0]}. Replace the temporary password with one only you know.</p>
          <PasswordForm email={account.email} temporary cancel="Sign out" onCancel={signOut} />
        </section>
      )}
      <Toaster />
    </main>
  )
}
