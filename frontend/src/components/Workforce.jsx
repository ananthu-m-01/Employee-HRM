import { satisfaction } from '../data/hrmData'
import { number, percent } from '../lib/format'

const share = (count, total) => (count / total) * 100
const surveyed = satisfaction.reduce((sum, item) => sum + item.count, 0)

export function SatisfactionCard() {
  return (
    <section className="card">
      <h2>Employee satisfaction</h2>
      <div className="blocks">
        {satisfaction.map((item, index) => (
          <div key={item.label} style={{ flexGrow: item.count }}>
            <span className={`block hatch fill-${index === 0 ? 1 : 3}`} aria-hidden="true" />
          </div>
        ))}
      </div>
      <dl className="blocks-key">
        {satisfaction.map((item, index) => (
          <div key={item.label}>
            <dt><span className={`key fill-${index === 0 ? 1 : 3}`} />{item.label}</dt>
            <dd>{percent(share(item.count, surveyed))}</dd>
            <dd className="muted">{number(item.count)} employees</dd>
          </div>
        ))}
      </dl>
    </section>
  )
}

const RADIUS = 78
const STROKE = 20
const GAP = 1.2 // percent of the arc left clear between parts

export function WorkingFormatCard({ items, headcount }) {
  const arcs = items.map((item, index) => ({
    label: item.label,
    start: share(items.slice(0, index).reduce((sum, previous) => sum + previous.count, 0), headcount),
    size: share(item.count, headcount),
  }))
  return (
    <section className="card">
      <h2>Working format</h2>
      <div className="gauge-row">
        <ul className="gauge-key">
          {items.map((item, index) => (
            <li key={item.label}><span className={`key fill-${index + 1}`} /><strong>{percent(share(item.count, headcount), 1)}</strong> {item.label}</li>
          ))}
        </ul>
        <div className="gauge">
          <svg viewBox="0 0 180 98" aria-hidden="true">
            {arcs.map((arc, index) => (
              <path
                key={arc.label}
                className={`stroke-${index + 1}`}
                d={`M${90 - RADIUS},92A${RADIUS},${RADIUS} 0 0 1 ${90 + RADIUS},92`}
                pathLength="100"
                strokeWidth={STROKE}
                strokeDasharray={`${arc.size - (index < arcs.length - 1 ? GAP : 0)} 100`}
                strokeDashoffset={-arc.start}
              />
            ))}
          </svg>
          <p><strong>{number(headcount)}</strong><span className="muted">employees</span></p>
        </div>
      </div>
    </section>
  )
}

export function StatusCard({ items, headcount }) {
  return (
    <section className="card">
      <h2>Employee status</h2>
      <p className="total"><span className="muted">Total employees</span> <strong>{number(headcount)}</strong></p>
      <div className="track" aria-hidden="true">
        {items.map((item, index) => <span key={item.label} className={`hatch fill-${index + 1}`} style={{ flexGrow: item.count }} />)}
      </div>
      <ul className="status-list">
        {items.map((item, index) => (
          <li key={item.label}>
            <span className={`key fill-${index + 1}`} />
            <span>{item.label}</span>
            <span className="muted">{number(item.count)}</span>
            <strong>{percent(share(item.count, headcount))}</strong>
          </li>
        ))}
      </ul>
    </section>
  )
}
