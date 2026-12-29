const WIDTH = 188
const GAP = 14

export default function Tooltip({ chart, title, rows }) {
  const open = chart.active !== null
  const anchor = open ? chart.x(chart.active) : 0
  const flip = anchor + WIDTH + GAP > chart.width
  const left = Math.max(0, flip ? anchor - WIDTH - GAP : anchor + GAP)
  return (
    <div className="tooltip" role="status" hidden={!open} style={{ width: WIDTH, transform: `translateX(${left}px)` }}>
      {open && (
        <>
          <p>{title}</p>
          {rows.map((row) => (
            <div key={row.label}>
              {row.tone ? <span className={`key ${row.tone}`} /> : <span />}
              <span>{row.label}</span>
              <strong>{row.value}</strong>
            </div>
          ))}
        </>
      )}
    </div>
  )
}
