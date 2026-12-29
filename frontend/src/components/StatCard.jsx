import { number } from '../lib/format'
import Icon from './Icon'
import Sparkline from './Sparkline'

// `tone` 1-3 picks the violet, teal or coral used across the charts. Give `previous` and
// `versus` to compare with an earlier figure, or a `note` to say something else.
export default function StatCard({ icon, tone, label, value, previous, current, versus, risingIsGood = true, note, trend }) {
  const difference = previous === undefined ? null : current - previous
  const rising = difference > 0
  return (
    <article className={`card stat tone-${tone}`}>
      <span className="orb"><Icon name={icon} size={20} /></span>
      <div className="stat-text">
        <h2>{label}</h2>
        <p className="figure">{value}</p>
        <p className="muted">
          {difference === null ? note : difference === 0 ? `Same as ${versus}` : (
            <><span className={rising === risingIsGood ? 'trend-good' : 'trend-bad'}>{rising ? '+' : '−'}{number(Math.abs(difference))}</span> vs {versus}</>
          )}
        </p>
      </div>
      {trend && <Sparkline values={trend} id={`spark-${tone}`} />}
    </article>
  )
}
