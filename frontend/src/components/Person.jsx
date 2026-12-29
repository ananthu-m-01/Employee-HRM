import Avatar from './Avatar'

// The button stretches over its whole table row, so any click on the row opens it.
export default function Person({ employee, onOpen }) {
  return (
    <div className="person">
      <Avatar name={employee.name} />
      <div>
        <button type="button" className="person-name" onClick={onOpen}>{employee.name}</button>
        <p className="muted">{employee.title}</p>
      </div>
    </div>
  )
}
