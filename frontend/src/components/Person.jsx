import Avatar from './Avatar'

// With `onOpen`, the name is a button that stretches over its whole table row, so any click
// on the row opens it.
export default function Person({ employee, onOpen }) {
  return (
    <div className="person">
      <Avatar name={employee.name} />
      <div>
        {onOpen ? <button type="button" className="person-name" onClick={onOpen}>{employee.name}</button> : <p className="row-title">{employee.name}</p>}
        <p className="muted">{employee.title}</p>
      </div>
    </div>
  )
}
