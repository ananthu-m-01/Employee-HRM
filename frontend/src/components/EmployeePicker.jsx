import { useId, useState } from 'react'
import { useRemote, useSettled } from '../lib/useRemote'

// Finds one person by typing. `control` is what Field hands over; `onPick` gets the
// employee, or null while there isn't one.
export default function EmployeePicker({ control, onPick, placeholder = 'Type a name' }) {
  const id = useId()
  const [text, setText] = useState('')
  const [open, setOpen] = useState(false)
  const [active, setActive] = useState(0)
  const query = useSettled(text.trim())
  const { data, error, loading } = useRemote(open && query ? `employees?${new URLSearchParams({ q: query, limit: 8 })}` : null, { keep: true })
  const searching = loading || query !== text.trim()
  const found = open && query ? data?.items ?? [] : []

  function pick(employee) {
    setText(employee.name)
    setOpen(false)
    onPick(employee)
  }

  function handleKey(event) {
    if (!open) return
    if (event.key === 'ArrowDown' || event.key === 'ArrowUp') {
      setActive((current) => Math.max(0, Math.min(found.length - 1, current + (event.key === 'ArrowDown' ? 1 : -1))))
    } else if (event.key === 'Enter') {
      if (found[active] && !searching) pick(found[active])
    } else if (event.key === 'Escape') {
      setOpen(false)
    } else return
    event.preventDefault() // Escape would close the form, and Enter would send it
  }

  return (
    <>
      <input
        {...control}
        type="text"
        role="combobox"
        aria-expanded={found.length > 0}
        aria-controls={id}
        aria-autocomplete="list"
        aria-activedescendant={found[active] ? `${id}-${found[active].id}` : undefined}
        placeholder={placeholder}
        autoComplete="off"
        value={text}
        onChange={(event) => {
          setText(event.target.value)
          setOpen(true)
          setActive(0)
          onPick(null)
        }}
        onKeyDown={handleKey}
        onBlur={() => setOpen(false)}
      />
      {open && text.trim() && (
        <div className="options">
          <ul id={id} role="listbox" aria-label="People">
            {found.map((employee, index) => (
              <li
                key={employee.id}
                id={`${id}-${employee.id}`}
                role="option"
                aria-selected={index === active}
                onPointerDown={(event) => event.preventDefault()}
                onClick={() => pick(employee)}
              >
                <strong>{employee.name}</strong>
                <span className="muted">{employee.title}, {employee.location}</span>
              </li>
            ))}
          </ul>
          {found.length === 0 && <p className="muted" role="status">{error ?? (searching ? 'Searching…' : 'No one matches.')}</p>}
          {found.length > 0 && data.total > found.length && <p className="muted">Keep typing to narrow it down.</p>}
        </div>
      )}
    </>
  )
}
