import { useId } from 'react'

// A labelled control with its hint or error underneath. `children` receives the
// props that tie the three together.
export default function Field({ label, error, hint, wide = false, children }) {
  const id = useId()
  const note = error ?? hint
  return (
    <div className={`field${wide ? ' field-wide' : ''}`}>
      <label htmlFor={id}>{label}</label>
      {children({ id, 'aria-invalid': error ? true : undefined, 'aria-describedby': note ? `${id}-note` : undefined })}
      {note && <p id={`${id}-note`} className={error ? 'field-error' : 'muted'}>{note}</p>}
    </div>
  )
}

export function Options({ items }) {
  return items.map((item) => <option key={item}>{item}</option>)
}
