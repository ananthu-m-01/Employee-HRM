import { useState } from 'react'
import { Options } from '../components/Field'
import Icon from '../components/Icon'
import ShowMore from '../components/ShowMore'
import Status from '../components/Status'
import { departments, TODAY } from '../data/hrmData'
import { reportPeriods, reports } from '../data/reports'
import { download } from '../lib/api'
import { longDate, money, number, percent, plural } from '../lib/format'
import { notify, notifyFailure } from '../lib/toast'
import { useLimit, useRemote } from '../lib/useRemote'

const show = {
  date: longDate,
  money,
  number,
  decimal: (value) => value.toFixed(1),
  percent: (value) => percent(value, 1),
  days: (value) => plural(value, 'day'),
  status: (value) => <Status>{value}</Status>,
}
const isNumber = (column) => column.type === 'number' || column.type === 'money'

export default function Reports() {
  const [reportId, setReportId] = useState(reports[0].id)
  const [department, setDepartment] = useState('')
  const [period, setPeriod] = useState('all')
  const [saving, setSaving] = useState(false)
  const report = reports.find((item) => item.id === reportId)
  const { from, to } = reportPeriods.find((item) => item.id === (report.dated ? period : 'all'))
  const filters = new URLSearchParams({ department, ...(from && { from, to }) }).toString()
  const [limit, showMore] = useLimit(`${reportId}?${filters}`)
  const { data, error, loading } = useRemote(`reports/${reportId}?${filters}&limit=${limit}`, { keep: true })
  const highest = Math.max(1, ...(data?.breakdown.map((item) => item.value) ?? []))

  async function save() {
    if (saving) return
    setSaving(true)
    const name = [report.label, department, TODAY].filter(Boolean).join(' ').toLowerCase().replaceAll(' ', '-')
    try {
      await download(`reports/${reportId}/file?${filters}`, `${name}.csv`)
      notify(`${report.label} exported, ${plural(data.total, 'row')}`)
    } catch (problem) {
      notifyFailure(problem.message)
    }
    setSaving(false)
  }

  return (
    <>
      <header className="page-header"><h1>Reports</h1></header>
      <div className="report-list" role="group" aria-label="Choose a report">
        {reports.map((item) => (
          <button key={item.id} type="button" className="card report-choice" aria-pressed={item.id === reportId} onClick={() => setReportId(item.id)}>
            <Icon name={item.icon} size={20} />
            <span><strong>{item.label}</strong><span className="muted">{item.note}</span></span>
          </button>
        ))}
      </div>
      <div className="board">
        <section className="card" aria-labelledby="report-title">
          <header className="section-header">
            <h2 id="report-title">{report.label}</h2>
            <div className="report-tools">
              {report.dated && (
                <select aria-label="Dates" value={period} onChange={(event) => setPeriod(event.target.value)}>
                  {reportPeriods.map((item) => <option key={item.id} value={item.id}>{item.label}</option>)}
                </select>
              )}
              <select aria-label="Department" value={department} onChange={(event) => setDepartment(event.target.value)}>
                <option value="">All departments</option>
                <Options items={departments} />
              </select>
              <button type="button" className="button button-primary" disabled={saving || !data?.total} onClick={save}>{saving ? 'Preparing…' : 'Export CSV'}</button>
            </div>
          </header>
          {error || !data ? <p className="muted panel-note" role="status">{error ?? 'Loading…'}</p> : data.total === 0 ? (
            <div className="empty">
              <h2>Nothing to report</h2>
              <p className="muted">Nothing matches these filters.</p>
              <button type="button" className="button" onClick={() => { setDepartment(''); setPeriod('all') }}>Clear filters</button>
            </div>
          ) : (
            <div className="scroller report-table" aria-busy={loading} tabIndex={0} role="region" aria-label={`${report.label} preview`}>
              <table>
                <thead><tr>{data.columns.map((column) => <th key={column.id} className={isNumber(column) ? 'numeric' : undefined}>{column.label}</th>)}</tr></thead>
                <tbody>
                  {data.rows.map((row) => (
                    <tr key={row.id}>
                      {data.columns.map((column) => {
                        const value = row[column.id]
                        const empty = value === undefined || value === null || value === ''
                        return <td key={column.id} className={isNumber(column) ? 'numeric' : undefined}>{empty ? '–' : (show[column.type]?.(value) ?? value)}</td>
                      })}
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
          {data && !error && <ShowMore shown={data.rows.length} total={data.total} onMore={showMore} />}
        </section>
        <section className="card report-summary">
          <h2>Summary</h2>
          <dl className="details" role="status">
            {data?.figures.map(({ label, value, type }) => <div key={label}><dt>{label}</dt><dd><strong>{show[type](value)}</strong></dd></div>)}
          </dl>
          {data?.breakdown.length > 0 && (
            <>
              <h3>{data.measure.label}</h3>
              <ul className="bars" key={reportId}>
                {data.breakdown.map((item) => (
                  <li key={item.name}>
                    <span>{item.name}</span>
                    <strong>{show[data.measure.type](item.value)}</strong>
                    <span className="bar-track"><span className="fill-1" style={{ width: `${(item.value / highest) * 100}%` }} /></span>
                  </li>
                ))}
              </ul>
            </>
          )}
        </section>
      </div>
    </>
  )
}
