import { useState } from 'react'
import EmployeeForm from '../components/EmployeeForm'
import EmployeePanel from '../components/EmployeePanel'
import Icon from '../components/Icon'
import Person from '../components/Person'
import ShowMore from '../components/ShowMore'
import Status from '../components/Status'
import { contractTypes, departments } from '../data/hrmData'
import { longDate, number } from '../lib/format'
import { useLimit, useRemote, useSettled } from '../lib/useRemote'

const columns = [
  { id: 'name', label: 'Employee' },
  { id: 'department', label: 'Department' },
  { id: 'location', label: 'Location', className: 'hide-tablet' },
  { id: 'lead', label: 'Lead', className: 'hide-tablet' },
  { id: 'type', label: 'Contract' },
  { id: 'start', label: 'Started' },
  { id: 'status', label: 'Status' },
]

function Filter({ label, all, options, value, onChange }) {
  return (
    <select aria-label={label} value={value} onChange={(event) => onChange(event.target.value)}>
      <option value="">{all}</option>
      {options.map((option) => <option key={option}>{option}</option>)}
    </select>
  )
}

export default function Employees() {
  const [query, setQuery] = useState('')
  const [department, setDepartment] = useState('')
  const [type, setType] = useState('')
  const [sort, setSort] = useState({ id: 'name', descending: false })
  const [selected, setSelected] = useState(null)
  const [adding, setAdding] = useState(false)

  const search = useSettled(query.trim())
  const view = new URLSearchParams({ q: search, department, type, sort: sort.id, descending: sort.descending }).toString()
  const [limit, showMore] = useLimit(view)
  const { data, error, loading, path } = useRemote(`employees?${view}&limit=${limit}`, { keep: true })
  const rows = data?.items ?? []
  const filtered = /[?&](q|department|type)=[^&]/.test(path) // for the rows on show, while new ones load

  function clear() {
    setQuery('')
    setDepartment('')
    setType('')
  }

  return (
    <>
      <header className="page-header">
        <h1>Employees</h1>
        <p className="muted" role="status">{data && `${number(data.total)} ${filtered ? (data.total === 1 ? 'match' : 'matches') : 'in total'}`}</p>
        <button type="button" className="button button-primary" onClick={() => setAdding(true)}>Add employee</button>
      </header>
      <section className="card">
      <div className="toolbar">
        <label className="search">
          <Icon name="search" size={16} />
          <input type="search" aria-label="Search employees" placeholder="Name, title, location or lead" value={query} onChange={(event) => setQuery(event.target.value)} />
        </label>
        <Filter label="Department" all="All departments" options={departments} value={department} onChange={setDepartment} />
        <Filter label="Contract type" all="All contracts" options={contractTypes} value={type} onChange={setType} />
      </div>
      {error || !data ? <p className="muted panel-note" role="status">{error ?? 'Loading…'}</p> : rows.length === 0 ? (
        <div className="empty">
          <h2>No employees match</h2>
          <p className="muted">Try a different search or remove a filter.</p>
          <button type="button" className="button" onClick={clear}>Clear filters</button>
        </div>
      ) : (
        <table className="people" aria-busy={loading}>
          <thead>
            <tr>
              {columns.map((column) => {
                const active = sort.id === column.id
                return (
                  <th key={column.id} className={column.className} aria-sort={active ? (sort.descending ? 'descending' : 'ascending') : undefined}>
                    <button type="button" onClick={() => setSort({ id: column.id, descending: active && !sort.descending })}>
                      {column.label}
                      <Icon name={active ? (sort.descending ? 'down' : 'up') : 'sort'} size={14} />
                    </button>
                  </th>
                )
              })}
            </tr>
          </thead>
          <tbody>
            {rows.map((employee) => (
              <tr key={employee.id}>
                <td>
                  <Person employee={employee} onOpen={() => setSelected({ id: employee.id })} />
                </td>
                <td>{employee.department}</td>
                <td className="hide-tablet">{employee.location}</td>
                <td className="hide-tablet">{employee.lead}</td>
                <td>{employee.type}</td>
                <td className="nowrap">{longDate(employee.start)}</td>
                <td><Status>{employee.status}</Status></td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
      {data && !error && <ShowMore shown={rows.length} total={data.total} onMore={showMore} />}
      </section>
      {selected && <EmployeePanel selected={selected} />}
      {adding && <EmployeeForm onClosed={() => setAdding(false)} />}
    </>
  )
}
