import { series } from '../data/attendance'
import { curvePath } from '../lib/curve'
import { percent } from '../lib/format'
import { useChart } from '../lib/useChart'
import Tooltip from './Tooltip'

const LEFT = 44
const RIGHT = 16
const HEIGHT = 300
const TOP = { y: 24, height: 96 }
const BOTTOM = { y: 166, height: 96 }

// On time (about 85%) and late/absent (about 5-10%) get separate panels:
// on one shared axis the two small series would be flattened together.
export default function AttendanceChart({ points, range }) {
  const chart = useChart({ count: points.length, left: LEFT, right: RIGHT })
  const { x, active, width } = chart
  const onTimeMin = Math.floor(Math.min(...points.map((point) => point.onTime)) / 10) * 10
  const smallMax = Math.ceil(Math.max(...points.flatMap((point) => [point.late, point.absent])) / 10) * 10
  const panels = [
    { ...TOP, title: 'On time', min: onTimeMin, max: 100, lines: [series[0]] },
    { ...BOTTOM, title: 'Late arrival and absent', min: 0, max: smallMax, lines: [series[1], series[2]] },
  ]
  const y = (panel, value) => panel.y + panel.height * (1 - (value - panel.min) / (panel.max - panel.min))
  const point = active === null ? null : points[active]

  return (
    <div {...chart.props} aria-label={`Attendance chart, ${range}. Use the left and right arrow keys to read values.`}>
      <svg width={width} height={HEIGHT} aria-hidden="true">
        <defs>
          {series.map((line) => (
            <linearGradient key={line.id} id={`area-${line.id}`} x1="0" y1="0" x2="0" y2="1">
              <stop stopColor={`var(--c${line.tone})`} stopOpacity="0.22" /><stop offset="1" stopColor={`var(--c${line.tone})`} stopOpacity="0" />
            </linearGradient>
          ))}
          <linearGradient id="beam" x1="0" y1="0" x2="0" y2="1">
            <stop stopColor="var(--c2)" stopOpacity="0" /><stop offset="0.25" stopColor="var(--c2)" stopOpacity="0.55" />
            <stop offset="0.6" stopColor="var(--c1)" stopOpacity="0.65" /><stop offset="1" stopColor="var(--c3)" stopOpacity="0.15" />
          </linearGradient>
        </defs>
        {panels.map((panel) => (
          <g key={panel.title}>
            <text className="panel-title" x={0} y={panel.y - 11}>{panel.title}</text>
            {[panel.min, (panel.min + panel.max) / 2, panel.max].map((tick) => (
              <g key={tick}>
                <line className="grid-line" x1={LEFT} x2={width - RIGHT} y1={y(panel, tick)} y2={y(panel, tick)} />
                <text className="tick" x={LEFT - 10} y={y(panel, tick) + 4} textAnchor="end">{tick}%</text>
              </g>
            ))}
          </g>
        ))}
        {points.map((item, index) =>
          chart.showLabel(index) ? <text key={item.key} className="tick" x={x(index)} y={HEIGHT - 12} textAnchor="middle">{item.tick}</text> : null,
        )}
        {point && <rect x={x(active) - 5} y={TOP.y} width="10" height={BOTTOM.y + BOTTOM.height - TOP.y} rx="5" fill="url(#beam)" />}
        {panels.map((panel) =>
          panel.lines.map((line) => {
            const path = curvePath(points.map((item, index) => [x(index), y(panel, item[line.id])]))
            const base = panel.y + panel.height
            return (
              <g key={line.id}>
                <path className="area" d={`${path}L${x(points.length - 1)},${base}L${x(0)},${base}Z`} fill={`url(#area-${line.id})`} />
                <path className={`line line-${line.tone}`} d={path} pathLength="1" />
                {point && <circle className={`dot line-${line.tone}`} cx={x(active)} cy={y(panel, point[line.id])} r="5" />}
              </g>
            )
          }),
        )}
      </svg>
      <Tooltip
        chart={chart}
        title={point?.title}
        rows={point ? series.map((line) => ({ label: line.label, value: percent(point[line.id], 1), tone: `line-${line.tone}` })) : []}
      />
    </div>
  )
}
