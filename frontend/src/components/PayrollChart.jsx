import { payrollByMonth, payrollParts } from '../data/payroll'
import { millions } from '../lib/format'
import { useChart } from '../lib/useChart'
import Tooltip from './Tooltip'

const LEFT = 44
const HEIGHT = 280
const TOP = 12
const PLOT = 230
const MAX = 50e6

export default function PayrollChart() {
  const chart = useChart({ count: payrollByMonth.length, left: LEFT, right: 0, bands: true })
  const { x, active, width } = chart
  const y = (value) => TOP + PLOT * (1 - value / MAX)
  const bar = Math.min(36, chart.step * 0.6)
  const point = active === null ? null : payrollByMonth[active]

  return (
    <div {...chart.props} aria-label="Payroll cost each month in 2026. Use the left and right arrow keys to read values.">
      <svg width={width} height={HEIGHT} aria-hidden="true">
        {[0, 10e6, 20e6, 30e6, 40e6, 50e6].map((tick) => (
          <g key={tick}>
            <line className={tick === 0 ? 'zero-line' : 'grid-line'} x1={LEFT} x2={width} y1={y(tick)} y2={y(tick)} />
            <text className="tick" x={LEFT - 8} y={y(tick) + 4} textAnchor="end">{millions(tick, 0)}</text>
          </g>
        ))}
        {payrollByMonth.map((item, index) => {
          let sum = 0
          return (
            <g key={item.month} style={{ '--origin': `${y(0)}px`, '--order': index }} className={active !== null && active !== index ? 'dimmed' : undefined}>
              {payrollParts.map((part, partIndex) => {
                const bottom = y(sum)
                sum += item[part.id]
                const gap = partIndex === 0 ? 0 : 2
                return <rect key={part.id} className={`fill-${partIndex + 1} bar`} x={x(index) - bar / 2} y={y(sum)} width={bar} height={Math.max(1, bottom - y(sum) - gap)} rx="3" />
              })}
              {chart.showLabel(index) && <text className="tick" x={x(index)} y={HEIGHT - 12} textAnchor="middle">{item.month}</text>}
            </g>
          )
        })}
      </svg>
      <Tooltip
        chart={chart}
        title={point && `${point.month} 2026`}
        rows={point ? [
          { label: 'Total', value: millions(point.total) },
          ...payrollParts.map((part, index) => ({ label: part.label, value: millions(point[part.id]), tone: `fill-${index + 1}` })),
        ] : []}
      />
    </div>
  )
}
