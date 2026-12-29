import { lazy, Suspense, useEffect } from 'react'
import './App.css'
import Header from './components/Header'
import LoadFailed from './components/LoadFailed'
import Sidebar from './components/Sidebar'
import Skeleton from './components/Skeleton'
import Toaster from './components/Toaster'
import { TODAY } from './data/hrmData'
import { plural } from './lib/format'
import { useRoute } from './lib/router'
import { useHrm, useLoading } from './lib/store'
import Overview from './pages/Overview'

const load = {
  employees: () => import('./pages/Employees'),
  attendance: () => import('./pages/Attendance'),
  leave: () => import('./pages/Leave'),
  calendar: () => import('./pages/Calendar'),
  payroll: () => import('./pages/Payroll'),
  reports: () => import('./pages/Reports'),
  settings: () => import('./pages/Settings'),
}

// Phones have room for four tabs; pages marked `more` sit behind a More button there.
const pages = [
  { id: 'overview', label: 'Overview', Page: Overview },
  { id: 'employees', label: 'Employees', Page: lazy(load.employees) },
  { id: 'attendance', label: 'Attendance', Page: lazy(load.attendance), more: true },
  { id: 'leave', label: 'Leave', Page: lazy(load.leave) },
  { id: 'calendar', label: 'Calendar', Page: lazy(load.calendar) },
  { id: 'payroll', label: 'Payroll', Page: lazy(load.payroll), more: true },
  { id: 'reports', label: 'Reports', Page: lazy(load.reports), more: true },
  { id: 'settings', label: 'Settings', Page: lazy(load.settings) },
]
const pageIds = pages.map((page) => page.id)

export default function App() {
  const route = useRoute(pageIds)
  const { employees, requests } = useHrm()
  const { status, message } = useLoading()
  const { Page, label } = pages.find((page) => page.id === route)
  const pending = requests.filter((request) => request.status === 'pending').length
  const newcomer = employees
    .filter((employee) => employee.status === 'Onboarding' && employee.start <= TODAY)
    .sort((a, b) => b.start.localeCompare(a.start))[0]

  useEffect(() => {
    document.title = `${label} · Employee HRM`
  }, [label])

  const notifications = [
    ...(pending > 0 ? [{ text: `${plural(pending, 'leave request')} to review`, href: '#/leave' }] : []),
    { text: 'December payroll is ready', href: '#/payroll' },
    ...(newcomer ? [{ text: `${newcomer.name} started onboarding`, href: '#/employees' }] : []),
  ]

  return (
    <div className="app">
      <div className="backdrop" aria-hidden="true"><i /><i /><i /></div>
      <Header notifications={notifications} />
      <Sidebar
        pages={pages}
        route={route}
        counts={{ leave: pending }}
        onPreload={(id) => load[id]?.()}
      />
      <main tabIndex={-1}>
        {status === 'failed' ? <LoadFailed message={message} /> : status === 'loading' ? <Skeleton /> : (
          <Suspense fallback={<Skeleton />}>
            <Page />
          </Suspense>
        )}
      </main>
      <Toaster />
    </div>
  )
}
