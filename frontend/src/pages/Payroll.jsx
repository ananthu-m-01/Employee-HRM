import PayrollChart from '../components/PayrollChart'
import StatCard from '../components/StatCard'
import { PAYDAY, payrollByMonth, payrollByTeam, payrollParts } from '../data/payroll'
import { change, millions, money, number, percent, shortDate } from '../lib/format'

const current = payrollByMonth.at(-1)
const previous = payrollByMonth.at(-2)
const difference = change(current.total, previous.total)
const highest = payrollByTeam[0].cost

export default function Payroll() {
  return (
    <>
      <header className="page-header"><h1>Payroll</h1></header>
      <div className="stats">
        <StatCard icon="payroll" tone={1} label="December payroll" value={millions(current.total)} note={`${difference >= 0 ? '+' : '−'}${Math.abs(difference)}% vs November`} trend={payrollByMonth.map((month) => month.total)} />
        <StatCard icon="employees" tone={2} label="Average per person" value={money(current.total / current.people)} note={`${number(current.people)} people`} />
        <StatCard icon="leave" tone={3} label="Payday" value={shortDate(PAYDAY)} note="Ready to pay" />
      </div>
      <section className="card">
        <header className="section-header">
          <h2>Monthly cost, 2026</h2>
          <ul className="legend">
            {payrollParts.map((part, index) => <li key={part.id}><span className={`key fill-${index + 1}`} />{part.label}</li>)}
          </ul>
        </header>
        <PayrollChart />
      </section>
      <section className="card">
        <header className="section-header"><h2>December cost by team</h2></header>
        <table className="teams">
          <thead>
            <tr><th>Team</th><th className="numeric hide-mobile">People</th><th className="numeric hide-mobile">Per person</th><th className="numeric">Cost</th><th className="numeric">Share</th><th className="team-bar" aria-hidden="true" /></tr>
          </thead>
          <tbody>
            {payrollByTeam.map((team) => (
              <tr key={team.name}>
                <td>{team.name}</td>
                <td className="numeric hide-mobile">{number(team.people)}</td>
                <td className="numeric hide-mobile">{money(team.cost / team.people)}</td>
                <td className="numeric">{millions(team.cost)}</td>
                <td className="numeric">{percent((team.cost / current.total) * 100)}</td>
                <td className="team-bar" aria-hidden="true"><span className="bar-track"><span className="fill-1" style={{ width: `${(team.cost / highest) * 100}%` }} /></span></td>
              </tr>
            ))}
          </tbody>
        </table>
      </section>
    </>
  )
}
