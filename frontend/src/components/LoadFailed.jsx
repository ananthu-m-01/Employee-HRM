import { load } from '../lib/store'

export default function LoadFailed({ message }) {
  return (
    <section className="card load-failed" role="alert">
      <h1>Nothing to show yet</h1>
      <p className="muted">{message}</p>
      <button type="button" className="button button-primary" onClick={load}>Try again</button>
    </section>
  )
}
