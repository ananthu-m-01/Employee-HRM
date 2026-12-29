import { monthName, number } from '../lib/format'
import { useChart } from '../lib/useChart'
import Tooltip from './Tooltip'

const LEFT = 36
const HEIGHT = 300
const TOP = 16
const PLOT = 246
const STEPS = [1, 2, 5, 10, 20, 25, 50, 100, 200, 250, 500, 1000, 2000, 2500, 5000]

// Joiners grow up from zero and leavers grow down, on one shared scale.
export default function MovementChart({ months, joined, resigned, headcountByMonth }) {
  const chart = useChart({ count: months.length, left: LEFT, right: 4, bands: true })
  const { x, active, width } = chart
  const most = Math.max(...joined, ...resigned)
  const half = STEPS.find((step) => step * 2 >= most) ?? most / 2
  const limit = half * 2
  const zero = TOP + PLOT / 2
  const size = (value) => (value / limit) * (PLOT / 2)
  const bar = Math.min(18, chart.step * 0.56)

  return (
    <div {...chart.props} aria-label="People who joined and resigned in each of the last 12 months. Use the left and right arrow keys to read values.">
      <svg width={width} height={HEIGHT} aria-hidden="true">
        {[limit, half, 0, -half, -limit].map((tick) => (
          <g key={tick}>
            <line className={tick === 0 ? 'zero-line' : 'grid-line'} x1={LEFT} x2={width} y1={zero - size(tick)} y2={zero - size(tick)} />
            <text className="tick" x={LEFT - 8} y={zero - size(tick) + 4} textAnchor="end">{Math.abs(tick)}</text>
          </g>
        ))}
        {months.map((month, index) => (
          <g key={month} style={{ '--origin': `${zero}px`, '--order': index }} className={active !== null && active !== index ? 'dimmed' : undefined}>
            <path className="fill-2 bar" d={barPath(x(index) - bar / 2, zero - 1, bar, -size(joined[index]))} />
            <path className="fill-3 bar" d={barPath(x(index) - bar / 2, zero + 1, bar, size(resigned[index]))} />
            {chart.showLabel(index) && <text className="tick" x={x(index)} y={HEIGHT - 12} textAnchor="middle">{monthName(`${month}-01`).slice(0, 3)}</text>}
          </g>
        ))}
      </svg>
      <Tooltip
        chart={chart}
        title={active === null ? '' : monthName(`${months[active]}-01`)}
        rows={active === null ? [] : [
          { label: 'Joined', value: number(joined[active]), tone: 'fill-2' },
          { label: 'Resigned', value: number(resigned[active]), tone: 'fill-3' },
          { label: 'Headcount', value: number(headcountByMonth[active]) },
        ]}
      />
    </div>
  )
}

// A bar from the baseline with only its far end rounded. Negative height goes up.
function barPath(left, base, width, height) {
  const radius = Math.min(3, width / 2, Math.abs(height)) * Math.sign(height)
  const end = base + height
  const corner = Math.abs(radius)
  return `M${left},${base}V${end - radius}Q${left},${end} ${left + corner},${end}H${left + width - corner}Q${left + width},${end} ${left + width},${end - radius}V${base}Z`
}
