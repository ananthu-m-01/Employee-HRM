import { show } from '../lib/show'

const isNumber = (column) => ['number', 'decimal', 'money'].includes(column.type)

// Rows from the backend, which says what its columns are.
export default function DataTable({ label, columns, rows, busy = false }) {
  return (
    <div className="scroller report-table" aria-busy={busy} tabIndex={0} role="region" aria-label={label}>
      <table>
        <thead><tr>{columns.map((column) => <th key={column.id} className={isNumber(column) ? 'numeric' : undefined}>{column.label}</th>)}</tr></thead>
        <tbody>
          {rows.map((row, index) => (
            <tr key={row.id ?? index}>
              {columns.map((column) => {
                const value = row[column.id]
                const empty = value === undefined || value === null || value === ''
                return <td key={column.id} className={isNumber(column) ? 'numeric' : undefined}>{empty ? '–' : (show[column.type]?.(value) ?? value)}</td>
              })}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  )
}
