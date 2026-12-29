import AttendanceOverview from '../components/AttendanceOverview'
import LeaveRequests from '../components/LeaveRequests'
import MovementChart from '../components/MovementChart'
import RecentEmployees from '../components/RecentEmployees'
import StatCard from '../components/StatCard'
import { SatisfactionCard, StatusCard, WorkingFormatCard } from '../components/Workforce'
import { headcountLastYear, resigned } from '../data/hrmData'
import { getWorkforce } from '../data/workforce'
import { number } from '../lib/format'
import { useHrm } from '../lib/store'

export default function Overview() {
  const { headcount, headcountByMonth, joined, workingFormat, employeeStatus } = getWorkforce(useHrm().employees)
  return (
    <>
      <h1 className="sr-only">Overview</h1>
      <div className="board">
        <div className="stack">
          <div className="stats">
            <StatCard icon="employees" tone={1} label="Total employees" value={number(headcount)} current={headcount} previous={headcountLastYear} note="vs last year" trend={headcountByMonth} />
            <StatCard icon="joined" tone={2} label="New employees" value={number(joined.at(-1))} current={joined.at(-1)} previous={joined.at(-2)} note="vs last month" trend={joined} />
            <StatCard icon="resigned" tone={3} label="Resigned employees" value={number(resigned.at(-1))} current={resigned.at(-1)} previous={resigned.at(-2)} risingIsGood={false} note="vs last month" trend={resigned} />
          </div>
          <section className="card"><AttendanceOverview title="Attendance overview" /></section>
          <RecentEmployees />
        </div>
        <div className="stack stack-side">
          <SatisfactionCard />
          <WorkingFormatCard items={workingFormat} headcount={headcount} />
          <StatusCard items={employeeStatus} headcount={headcount} />
          <section className="card">
            <header className="section-header">
              <h2>Leave to review</h2>
              <a className="button" href="#/leave">View all</a>
            </header>
            <LeaveRequests />
          </section>
        </div>
      </div>
      <section className="card">
        <header className="section-header">
          <h2>Joined and resigned</h2>
          <ul className="legend">
            <li><span className="key fill-2" />Joined</li>
            <li><span className="key fill-3" />Resigned</li>
          </ul>
        </header>
        <MovementChart joined={joined} headcountByMonth={headcountByMonth} />
      </section>
    </>
  )
}
