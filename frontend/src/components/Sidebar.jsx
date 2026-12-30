import { useRef } from 'react'
import Avatar from './Avatar'
import Icon from './Icon'

export default function Sidebar({ account, pages, route, counts, onPreload }) {
  const popover = useRef(null)
  const role = account.role !== 'HR' ? 'Employee' : `HR, ${account.country ?? 'all countries'}`
  const extra = pages.filter((page) => page.more)
  const inMore = extra.some((page) => page.id === route)
  return (
    <div className="sidebar">
      <div className="profile" title={account.email}>
        <span className="profile-photo"><Avatar name={account.name} large /></span>
        <div>
          <p className="profile-name">Hello, {account.name.split(' ')[0]}</p>
          <p className="muted">{role}</p>
        </div>
      </div>
      <nav className="nav" aria-label="Main">
        {pages.map(({ id, label, more }) => (
          <a
            key={id}
            href={`#/${id}`}
            className={`nav-item${id === 'settings' ? ' nav-settings' : ''}${more ? ' nav-extra' : ''}`}
            title={label}
            aria-current={route === id ? 'page' : undefined}
            onPointerEnter={() => onPreload(id)}
            onFocus={() => onPreload(id)}
          >
            {route === id && <span className="nav-active" />}
            <Icon name={id} size={20} />
            <span className="nav-label">{label}</span>
            {counts[id] > 0 && <span className="count" aria-label={`${counts[id]} to review`}>{counts[id]}</span>}
          </a>
        ))}
        {extra.length > 0 && <button type="button" className="nav-item nav-more" popoverTarget="more-pages" aria-current={inMore ? 'true' : undefined}>
          {inMore && <span className="nav-active" />}
          <Icon name="more" size={20} />
          <span className="nav-label">More</span>
        </button>}
      </nav>
      <div ref={popover} id="more-pages" className="popover more-pages" popover="auto">
        <ul>
          {extra.map(({ id, label }) => (
            <li key={id}>
              <a href={`#/${id}`} aria-current={route === id ? 'page' : undefined} onClick={() => popover.current.hidePopover()}><Icon name={id} size={20} />{label}</a>
            </li>
          ))}
        </ul>
      </div>
    </div>
  )
}
