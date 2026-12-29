import { useRef } from 'react'
import Icon from './Icon'

export default function Notifications({ items }) {
  const popover = useRef(null)
  return (
    <>
      <button type="button" className="icon-button" aria-label={`Notifications, ${items.length} new`} popoverTarget="notifications">
        <Icon name="bell" />
        {items.length > 0 && <span className="badge" />}
      </button>
      <div ref={popover} id="notifications" className="popover" popover="auto">
        <h2>Notifications</h2>
        {items.length === 0 ? <p className="muted">You’re all caught up.</p> : (
          <ul>
            {items.map((item) => (
              <li key={item.text}><a href={item.href} onClick={() => popover.current.hidePopover()}>{item.text}</a></li>
            ))}
          </ul>
        )}
      </div>
    </>
  )
}
