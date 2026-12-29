import { useSyncExternalStore } from 'react'
import { transition } from './transition'

// index.html applies the saved theme before first paint; this keeps it in sync.
const KEY = 'theme'
const systemDark = matchMedia('(prefers-color-scheme: dark)')
const listeners = new Set()

function readChoice() {
  try {
    const saved = localStorage.getItem(KEY)
    return saved === 'dark' || saved === 'light' ? saved : 'system'
  } catch {
    return 'system'
  }
}

const resolve = (choice) => (choice === 'system' ? (systemDark.matches ? 'dark' : 'light') : choice)
let state = { choice: readChoice(), theme: resolve(readChoice()) }

function update(choice) {
  state = { choice, theme: resolve(choice) }
  transition(() => {
    document.documentElement.dataset.theme = state.theme
    listeners.forEach((listener) => listener())
  })
}

export function setTheme(choice) {
  try {
    if (choice === 'system') localStorage.removeItem(KEY)
    else localStorage.setItem(KEY, choice)
  } catch {
    // Storage is blocked: the choice still applies until the page reloads.
  }
  update(choice)
}

export const toggleTheme = () => setTheme(state.theme === 'dark' ? 'light' : 'dark')

systemDark.addEventListener('change', () => {
  if (state.choice === 'system') update('system')
})

function subscribe(listener) {
  listeners.add(listener)
  return () => listeners.delete(listener)
}

export const useTheme = () => useSyncExternalStore(subscribe, () => state)
