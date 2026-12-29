export default function LoadFailed({ message, onRetry }) {
  return (
    <section className="card load-failed" role="alert">
      <h1>Nothing to show yet</h1>
      <p className="muted">{message}</p>
      <button type="button" className="button button-primary" onClick={onRetry}>Try again</button>
    </section>
  )
}
