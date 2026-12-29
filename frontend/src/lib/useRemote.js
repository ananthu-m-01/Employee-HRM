import { useEffect, useState } from 'react'
import { api } from './api'
import { useRevision } from './store'

// Reads something from the backend, again whenever something is saved. With `keep`, what was
// there before stays until the new answer arrives. No path means nothing to read yet.
export function useRemote(path, { keep = false } = {}) {
  const revision = useRevision()
  const [result, setResult] = useState({})

  useEffect(() => {
    if (!path) return undefined
    const controller = new AbortController()
    api(path, 'GET', undefined, controller.signal).then(
      (data) => !controller.signal.aborted && setResult({ path, data }),
      (error) => !controller.signal.aborted && setResult({ path, error: error.message }),
    )
    return () => controller.abort()
  }, [path, revision])

  const current = result.path === path
  return { path: result.path, data: current || keep ? result.data : undefined, error: current ? result.error : undefined, loading: Boolean(path) && !current }
}

// Waits for a pause in typing, so a search isn't sent for every letter.
export function useSettled(value, delay = 250) {
  const [settled, setSettled] = useState(value)
  useEffect(() => {
    const timer = setTimeout(() => setSettled(value), delay)
    return () => clearTimeout(timer)
  }, [value, delay])
  return settled
}

const PAGE = 100
export const MOST = 1000 // the backend never sends more

// How many rows to ask for. `view` names what is on show (filters and sorting), so a
// different view starts from the top but an edit keeps your place.
export function useLimit(view) {
  const [state, setState] = useState({ view, limit: PAGE })
  const limit = state.view === view ? state.limit : PAGE
  return [limit, () => setState({ view, limit: Math.min(MOST, limit + PAGE) })]
}
