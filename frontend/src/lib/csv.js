// Text starting with these would run as a formula when a spreadsheet opens the file.
const FORMULA = /^[=+\-@\t\r]/

function cell(value) {
  if (value === null || value === undefined) return ''
  if (typeof value === 'number') return String(value)
  const text = FORMULA.test(value) ? `'${value}` : String(value)
  return /[",\r\n]/.test(text) ? `"${text.replaceAll('"', '""')}"` : text
}

export const toCsv = (rows) => rows.map((row) => row.map(cell).join(',')).join('\r\n')

export function downloadCsv(name, rows) {
  // The mark at the start tells Excel the file is UTF-8, so accents survive.
  const url = URL.createObjectURL(new Blob(['\uFEFF', toCsv(rows)], { type: 'text/csv;charset=utf-8' }))
  const link = document.createElement('a')
  link.href = url
  link.download = name
  link.click()
  setTimeout(() => URL.revokeObjectURL(url), 1000)
}
