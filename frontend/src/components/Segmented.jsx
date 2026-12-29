export default function Segmented({ label, options, value, onChange }) {
  const index = options.findIndex((option) => option.id === value)
  return (
    <div className="segmented" role="group" aria-label={label} style={{ '--count': options.length }}>
      <span className="segmented-thumb" style={{ transform: `translateX(${index * 100}%)` }} />
      {options.map((option) => (
        <button key={option.id} type="button" aria-pressed={option.id === value} onClick={() => onChange(option.id)}>
          {option.label}
        </button>
      ))}
    </div>
  )
}
