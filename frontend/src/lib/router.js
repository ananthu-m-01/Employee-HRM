import { useEffect, useState } from 'react'
import { transition } from './transition'

// Pages live in the URL hash, so reload, back and shared links all work.
export function useRoute(ids) {
  const [fallback] = ids
  const read = () => {
    const id = location.hash.replace(/^#\/?/, '')
    return ids.includes(id) ? id : fallback
  }
  const [route, setRoute] = useState(read)

  useEffect(() => {
    const handle = () => {
      transition(() => setRoute(read()))
      const main = document.querySelector('main')
      main.scrollTo(0, 0) // desktop scrolls inside the window frame, phones scroll the page
      scrollTo(0, 0)
      main.focus({ preventScroll: true })
    }
    addEventListener('hashchange', handle)
    return () => removeEventListener('hashchange', handle)
  })

  return route
}
