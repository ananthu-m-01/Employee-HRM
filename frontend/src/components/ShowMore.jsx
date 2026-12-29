import { number } from '../lib/format'
import { MOST } from '../lib/useRemote'

export default function ShowMore({ shown, total, onMore }) {
  if (shown >= total) return null
  return (
    <div className="show-more">
      <p className="muted">First {number(shown)} of {number(total)}{shown >= MOST && '. Search or filter to see the rest.'}</p>
      {shown < MOST && <button type="button" className="button" onClick={onMore}>Show more</button>}
    </div>
  )
}
