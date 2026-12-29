import { useSyncExternalStore } from 'react'
import { localDay, TODAY } from '../data/hrmData'
import { api, onSignedOut } from './api'
import { clear, load, refresh } from './store'
import { dismissToast } from './toast'

// Who is signed in. `status` is 'loading', 'failed', 'signed-out' or 'signed-in'.
const listeners = new Set()
let state = { status: 'loading' }

function set(next) {
  state = next
  listeners.forEach((listener) => listener())
}

function enter(account) {
  set({ status: 'signed-in', account })
  // A temporary password has to be replaced before the backend shares anything.
  if (!account.temporaryPassword) load(account.role === 'HR')
}

export async function start() {
  set({ status: 'loading' })
  try {
    const { account } = await api('session')
    if (account) enter(account)
    else set({ status: 'signed-out' })
  } catch (error) {
    set({ status: 'failed', message: error.message })
  }
}
start()

onSignedOut(() => {
  clear()
  dismissToast() // it may be inside a form that is about to go
  set({ status: 'signed-out', message: 'You’ve been signed out. Sign in to carry on.' })
})

// When you come back to the tab, pick up what other people changed. If someone else has
// signed in from another tab since, start again as them.
document.addEventListener('visibilitychange', async () => {
  if (document.hidden || state.status !== 'signed-in') return
  // A new day changes most pages, but never throw away a form someone is filling in.
  if (localDay() !== TODAY && !document.querySelector('dialog.modal[open]')) {
    location.reload()
    return
  }
  try {
    const { account } = await api('session')
    if (account?.id !== state.account?.id || account?.role !== state.account?.role) location.reload()
    else await refresh()
  } catch {
    // Offline for a moment: keep showing what's here.
  }
})

export const signIn = async (email, password) => enter((await api('session', 'POST', { email, password })).account)
export async function changePassword(current, next) {
  const { account } = await api('session/password', 'PUT', { current, next })
  // Someone already at work keeps their page; only a first password opens the app.
  if (state.account.temporaryPassword) enter(account)
  else set({ status: 'signed-in', account })
}

export async function signOut() {
  await api('session', 'DELETE')
  // A fresh page, so nothing they saw is left behind for the next person.
  location.replace(location.pathname)
}

function subscribe(listener) {
  listeners.add(listener)
  return () => listeners.delete(listener)
}
export const useSession = () => useSyncExternalStore(subscribe, () => state)
