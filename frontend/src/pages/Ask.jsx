import { useRef, useState } from 'react'
import DataTable from '../components/DataTable'
import { api } from '../lib/api'
import { number, plural } from '../lib/format'
import { show } from '../lib/show'
import { notify, notifyFailure } from '../lib/toast'

const examples = [
  'Who in India has more than 10 leave days left?',
  'How many people work remotely in each department?',
  'Who was late yesterday?',
  'Whose contract is on probation in Design?',
]

function Answer({ asked, answer }) {
  const { problem, understood, country, query, total, columns, rows } = answer
  const nobody = country ? `No one matches in ${country}, the only country you cover.` : 'No one matches.'
  const isFigure = columns?.length === 1 && columns[0].id === 'result'

  async function copy() {
    try {
      await navigator.clipboard.writeText(query)
      notify('Query copied')
    } catch {
      notifyFailure('Couldn’t copy. Select the query and copy it instead.')
    }
  }

  return (
    <section className="card ask-answer" aria-labelledby="answer-title">
      <p className="muted">{asked}</p>
      <h2 id="answer-title">{problem ?? understood}</h2>
      {!problem && (
        <>
          {isFigure ? (
            <><p className="ask-figure">{typeof rows[0]?.result === 'number' ? show[columns[0].type](rows[0].result) : '–'}</p>{country && <p className="muted">In {country}, the only country you cover</p>}</>
          ) : total === 0 ? <p className="muted panel-note">{nobody}</p> : (
            <>
              <p className="muted">{rows.length < total ? `First ${number(rows.length)} of ${number(total)}` : plural(total, 'result')}{country && ` in ${country}`}</p>
              <DataTable label="Answer" columns={columns} rows={rows} />
            </>
          )}
          <details className="ask-query">
            <summary>Query used</summary>
            <pre tabIndex={0}><code>{query}</code></pre>
            <button type="button" className="button" onClick={copy}>Copy query</button>
          </details>
        </>
      )}
    </section>
  )
}

export default function Ask() {
  const [question, setQuestion] = useState('')
  const [asking, setAsking] = useState(false)
  const [error, setError] = useState(null)
  const [result, setResult] = useState(null)
  const busy = useRef(false)

  async function ask(text) {
    const asked = text.trim()
    if (!asked || busy.current) return
    busy.current = true
    setQuestion(asked)
    setAsking(true)
    setError(null)
    setResult(null)
    try {
      setResult({ asked, answer: await api('questions', 'POST', { question: asked }) })
    } catch (problem) {
      setError(problem.message)
    }
    busy.current = false
    setAsking(false)
  }

  return (
    <>
      <header className="page-header"><h1>Ask</h1></header>
      <section className="card">
        <form className="ask-form" onSubmit={(event) => { event.preventDefault(); ask(question) }}>
          <div className="field">
            <input type="text" aria-label="Your question" aria-describedby="ask-note" placeholder="Ask about your employees" maxLength={500} autoComplete="off" value={question} onChange={(event) => setQuestion(event.target.value)} />
          </div>
          <button type="submit" className="button button-primary" disabled={asking || !question.trim()}>{asking ? 'Asking…' : 'Ask'}</button>
        </form>
        <p id="ask-note" className="muted ask-note">Claude reads your question to choose what to look up. The answer comes from your records, which aren’t sent to it.</p>
        {!result && !asking && (
          <div className="ask-examples" role="group" aria-label="Examples">
            {examples.map((example) => <button key={example} type="button" className="button" onClick={() => ask(example)}>{example}</button>)}
          </div>
        )}
      </section>
      <div role="status">
        {asking && <section className="card"><p className="muted">Working out what to look up…</p></section>}
        {error && <section className="card"><p>{error}</p></section>}
        {result && <Answer {...result} />}
      </div>
    </>
  )
}
