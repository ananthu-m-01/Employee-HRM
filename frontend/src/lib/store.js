import { useMemo, useSyncExternalStore } from 'react'
import { api } from './api'
import { workingDays } from './format'

// Employees, leave requests and holidays, kept in step with the backend.
const paths = { employees: 'employees', requests: 'leave-requests', holidays: 'holidays' }
const listeners = new Set()
const empty = { status: 'loading', employees: [], requests: [], holidays: [] }
let state = empty
let changes = 0

function commit(next) {
  state = { ...state, ...next }
  listeners.forEach((listener) => listener())
}

// The backend leaves out empty dates; form controls need an empty string.
const tidy = (list, item) => (list === 'employees' ? { ...item, birthday: item.birthday ?? '' } : item)

// Employees only get their own records from the backend; HR gets everyone's.
export async function refresh() {
  if (state.status !== 'ready' && state.status !== 'loading') return
  const before = changes
  const lists = await Promise.all(Object.entries(paths).map(async ([list, path]) => [list, (await api(path)).map((item) => tidy(list, item))]))
  // Something was saved while this was loading, so it may already be out of date.
  if (before !== changes) return
  commit({ ...Object.fromEntries(lists), status: 'ready' })
}

export function load() {
  commit({ status: 'loading' })
  return refresh().catch((error) => commit({ status: 'failed', message: error.message }))
}

export function clear() {
  changes += 1 // anything still loading belongs to whoever was signed in
  commit(empty)
}

// Every change waits for the backend, and returns a function that undoes only that
// change. When the backend says no, someone else may have changed something: catch up.
async function send(path, method, body) {
  try {
    const saved = await api(path, method, body)
    changes += 1
    return saved
  } catch (error) {
    refresh().catch(() => {})
    throw error
  }
}

async function remove(list, id) {
  await send(`${paths[list]}/${id}`, 'DELETE')
  commit({ [list]: state[list].filter((entry) => entry.id !== id) })
}

async function add(list, item) {
  const saved = tidy(list, await send(paths[list], 'POST', item))
  commit({ [list]: [...state[list], saved] })
  return () => remove(list, saved.id)
}

async function put(list, id, path, body) {
  const saved = tidy(list, await send(path, 'PUT', body))
  commit({ [list]: state[list].map((entry) => (entry.id === id ? saved : entry)) })
}

async function update(list, id, changed) {
  const before = state[list].find((entry) => entry.id === id)
  const path = `${paths[list]}/${id}`
  await put(list, id, path, { ...before, ...changed })
  return () => put(list, id, path, before)
}

export const addEmployee = (employee) => add('employees', employee)
export const updateEmployee = (id, changed) => update('employees', id, changed)
export const addRequest = (request) => add('requests', request)
export const cancelRequest = (id) => remove('requests', id)
export async function decideRequest(id, status) {
  const before = state.requests.find((request) => request.id === id).status
  const decide = (next) => put('requests', id, `${paths.requests}/${id}/status`, { status: next })
  await decide(status)
  return () => decide(before)
}
export const addHoliday = (holiday) => add('holidays', holiday)
export const updateHoliday = (id, changed) => update('holidays', id, changed)
export async function removeHoliday(id) {
  const removed = state.holidays.find((holiday) => holiday.id === id)
  await remove('holidays', id)
  return () => add('holidays', removed)
}

function subscribe(listener) {
  listeners.add(listener)
  return () => listeners.delete(listener)
}

// Whether the first load is 'loading', 'ready' or 'failed', and why it failed.
export function useLoading() {
  const { status, message } = useSyncExternalStore(subscribe, () => state)
  return { status, message }
}

export function useHrm() {
  const { employees, requests, holidays } = useSyncExternalStore(subscribe, () => state)
  return useMemo(() => {
    const people = new Map(employees.map((employee) => [employee.id, employee]))
    return {
      employees,
      holidays,
      // `days` is worked out here, so changing the holidays updates every request.
      requests: requests
        .map((request) => ({ ...request, person: people.get(request.employeeId), days: workingDays(request.from, request.to, holidays) }))
        .filter((request) => request.person),
    }
  }, [employees, requests, holidays])
}
