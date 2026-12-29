import { flushSync } from 'react-dom'

// Cross-fades between two states of the page where the browser supports it.
export function transition(update) {
  const apply = () => flushSync(update)
  if (!document.startViewTransition || matchMedia('(prefers-reduced-motion: reduce)').matches) {
    apply()
    return
  }
  // A quick second change skips the first fade, which rejects `ready`; that is fine.
  document.startViewTransition(apply).ready.catch(() => {})
}
