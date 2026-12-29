// Shown while a page's code is loading.
export default function Skeleton() {
  return (
    <div className="skeleton" role="status" aria-label="Loading page">
      <span className="bone bone-title" />
      <div className="bone-strip"><span className="bone" /><span className="bone" /><span className="bone" /></div>
      <span className="bone bone-chart" />
      <span className="bone bone-row" /><span className="bone bone-row" /><span className="bone bone-row" />
    </div>
  )
}
