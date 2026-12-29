import { curvePath } from '../lib/curve'

const WIDTH = 120
const HEIGHT = 48
const PAD = 4

export default function Sparkline({ values, id }) {
  const min = Math.min(...values)
  const range = Math.max(...values) - min || 1 // a flat line when nothing changed
  const path = curvePath(values.map((value, index) => [
    (index / (values.length - 1)) * WIDTH,
    PAD + (1 - (value - min) / range) * (HEIGHT - PAD * 2),
  ]))
  return (
    <svg className="sparkline" viewBox={`0 0 ${WIDTH} ${HEIGHT}`} preserveAspectRatio="none" aria-hidden="true">
      <defs>
        <linearGradient id={id} x1="0" y1="0" x2="0" y2="1">
          <stop stopColor="var(--tone)" stopOpacity="0.32" /><stop offset="1" stopColor="var(--tone)" stopOpacity="0" />
        </linearGradient>
      </defs>
      <path d={`${path}L${WIDTH},${HEIGHT}L0,${HEIGHT}Z`} fill={`url(#${id})`} />
      <path className="sparkline-line" d={path} pathLength="1" />
    </svg>
  )
}
