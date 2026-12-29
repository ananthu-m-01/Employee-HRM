import { useSyncExternalStore } from 'react'

// One confirmation at a time; a new one replaces the last.
const listeners = new Set()
let current = null
let nextId = 1

function set(toast) {
  current = toast
  listeners.forEach((listener) => listener())
}

export const notify = (message, undo) => set({ id: nextId++, message, undo })
export const notifyFailure = (message) => set({ id: nextId++, message, failed: true })
export const dismissToast = () => set(null)

function subscribe(listener) {
  listeners.add(listener)
  return () => listeners.delete(listener)
}
export const useToast = () => useSyncExternalStore(subscribe, () => current)
