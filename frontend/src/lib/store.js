import { useMemo, useSyncExternalStore } from 'react'
import { api } from './api'
import { holidaysIn, leaveDays } from './leaveRules'

// What most pages need: leave requests, holidays, and either the workforce totals (HR) or
// your own record (`me`, for employees). Nobody ever loads the whole employee list; pages
// ask for the part they show with useRemote.
const paths = { requests: 'leave-requests', holidays: 'holidays' }
const listeners = new Set()
const empty = { status: 'loading', me: null, summary: null, requests: [], holidays: [], revision: 0 }
let state = empty
let changes = 0
let isHr = false

function commit(next) {
  state = { ...state, ...next }
  listeners.forEach((listener) => listener())
}

export async function refresh() {
  if (state.status !== 'ready' && state.status !== 'loading') return
  const before = changes
  const [workforce, requests, holidays] = await Promise.all([api(isHr ? 'employees/summary' : 'employees'), api(paths.requests), api(paths.holidays)])
  // Something was saved while this was loading, so it may already be out of date.
  if (before !== changes) return
  commit({ ...(isHr ? { summary: workforce } : { me: workforce.items[0] }), requests, holidays, revision: state.revision + 1, status: 'ready' })
}

export function load(hr = isHr) {
  isHr = hr
  commit({ status: 'loading' })
  return refresh().catch((error) => commit({ status: 'failed', message: error.message }))
}

export function clear() {
  changes += 1 // anything still loading belongs to whoever was signed in
  commit(empty)
}

const catchUp = () => { refresh().catch(() => {}) }

// Every change waits for the backend, and returns a function that undoes only that
// change. When the backend says no, someone else may have changed something: catch up.
async function send(path, method, body) {
  try {
    const saved = await api(path, method, body)
    changes += 1
    return saved
  } catch (error) {
    catchUp()
    throw error
  }
}

// Changing an employee can move the totals and the names on leave requests, so those reload.
async function sendEmployee(path, method, body) {
  const saved = await send(path, method, body)
  catchUp()
  return saved
}
export async function addEmployee(employee) {
  const { id } = await sendEmployee('employees', 'POST', employee)
  return () => sendEmployee(`employees/${id}`, 'DELETE')
}
export async function updateEmployee(employee, changed) {
  const path = `employees/${employee.id}`
  await sendEmployee(path, 'PUT', { ...employee, ...changed })
  return () => sendEmployee(path, 'PUT', employee)
}

async function remove(list, id) {
  await send(`${paths[list]}/${id}`, 'DELETE')
  commit({ [list]: state[list].filter((entry) => entry.id !== id), revision: state.revision + 1 })
}

async function add(list, item) {
  const saved = await send(paths[list], 'POST', item)
  commit({ [list]: [...state[list], saved], revision: state.revision + 1 })
  return () => remove(list, saved.id)
}

async function put(list, id, path, body) {
  const saved = await send(path, 'PUT', body)
  commit({ [list]: state[list].map((entry) => (entry.id === id ? saved : entry)), revision: state.revision + 1 })
}

// `before` is what they had, so it can be put back.
export async function setCompOff(employeeId, year, days, before) {
  const change = async (next) => {
    await send('leaves/comp-off', 'PUT', { employeeId, year, days: next })
    commit({ revision: state.revision + 1 })
  }
  await change(days)
  return () => change(before)
}

// 'check-in' or 'check-out'. The backend uses its own clock, so no time is sent.
export async function recordAttendance(action) {
  await send(`attendance/${action}`, 'POST')
  commit({ revision: state.revision + 1 })
}

export const addRequest = (request) => add('requests', request)
export const cancelRequest = (id) => remove('requests', id)
export async function decideRequest(id, status) {
  const before = state.requests.find((request) => request.id === id).status
  const decide = (next) => put('requests', id, `${paths.requests}/${id}/status`, { status: next })
  await decide(status)
  return () => decide(before)
}
export const addHoliday = (holiday) => add('holidays', holiday)
export async function updateHoliday(id, changed) {
  const before = state.holidays.find((holiday) => holiday.id === id)
  const path = `${paths.holidays}/${id}`
  await put('holidays', id, path, { ...before, ...changed })
  return () => put('holidays', id, path, before)
}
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

// Goes up whenever saved employees, leave or holidays may have changed.
export const useRevision = () => useSyncExternalStore(subscribe, () => state.revision)

export function useHrm() {
  const { me, summary, requests, holidays } = useSyncExternalStore(subscribe, () => state)
  return useMemo(() => ({
    me,
    summary,
    holidays,
    // `days` is worked out here, so changing the holidays updates every request.
    requests: requests.map((request) => ({
      ...request,
      person: { name: request.name, department: request.department },
      days: leaveDays(request.kind, request.from, request.to, holidaysIn(holidays, request.country)),
    })),
  }), [me, summary, requests, holidays])
}
