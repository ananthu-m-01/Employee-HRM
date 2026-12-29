import { useMemo, useSyncExternalStore } from 'react'
import { workingDays } from './format'
import { seedHolidays } from '../data/holidays'
import { seedEmployees } from '../data/hrmData'
import { seedRequests } from '../data/leave'

// Employees, leave requests and holidays, saved in this browser. When a backend exists,
// swap the bodies of the actions below for API calls; the pages won't change.
const KEY = 'hrm-data'
const VERSION = 2
const seed = { employees: seedEmployees, requests: seedRequests, holidays: seedHolidays }
const listeners = new Set()
let saveWorks = true

// Version 1 had no holidays or birthdays: keep everything saved and fill those in.
function upgrade(data) {
  if (data.version !== 1) return data
  const birthdays = new Map(seedEmployees.map((employee) => [employee.id, employee.birthday]))
  return {
    ...data,
    version: VERSION,
    holidays: seedHolidays,
    employees: data.employees.map((employee) => ({ ...employee, birthday: birthdays.get(employee.id) ?? '' })),
  }
}

function parse(text) {
  try {
    const { version, employees, requests, holidays } = upgrade(JSON.parse(text))
    const valid = version === VERSION && [employees, requests, holidays].every(Array.isArray)
    return valid ? { employees, requests, holidays } : seed
  } catch {
    return seed
  }
}

function read() {
  try {
    return parse(localStorage.getItem(KEY))
  } catch {
    return seed
  }
}

let state = read()

function commit(next) {
  state = next
  try {
    localStorage.setItem(KEY, JSON.stringify({ version: VERSION, ...state }))
    saveWorks = true
  } catch {
    saveWorks = false
  }
  listeners.forEach((listener) => listener())
}

// Keeps other open tabs in step.
addEventListener('storage', (event) => {
  if (event.key !== KEY && event.key !== null) return
  state = read()
  listeners.forEach((listener) => listener())
})

export const canSave = () => saveWorks

// Each action returns a function that undoes only that action.
function add(list, item) {
  const id = Math.max(0, ...state[list].map((entry) => entry.id)) + 1
  commit({ ...state, [list]: [...state[list], { ...item, id }] })
  return () => commit({ ...state, [list]: state[list].filter((entry) => entry.id !== id) })
}

function update(list, id, changes) {
  const before = state[list].find((entry) => entry.id === id)
  const replace = (item) => commit({ ...state, [list]: state[list].map((entry) => (entry.id === id ? item : entry)) })
  replace({ ...before, ...changes })
  return () => replace(before)
}

export function addEmployee(employee) {
  const undo = add('employees', employee)
  const { id } = state.employees.at(-1)
  return () => {
    undo()
    // Anything requested for them in the meantime goes too.
    commit({ ...state, requests: state.requests.filter((request) => request.employeeId !== id) })
  }
}
export const updateEmployee = (id, changes) => update('employees', id, changes)
export const addRequest = (request) => add('requests', { ...request, status: 'pending' })
export const decideRequest = (id, status) => update('requests', id, { status })
export const addHoliday = (holiday) => add('holidays', holiday)
export const updateHoliday = (id, changes) => update('holidays', id, changes)
export function removeHoliday(id) {
  const removed = state.holidays.find((holiday) => holiday.id === id)
  commit({ ...state, holidays: state.holidays.filter((holiday) => holiday.id !== id) })
  return () => commit({ ...state, holidays: [...state.holidays, removed] })
}
export function resetData() {
  const before = state
  commit(seed)
  return () => commit(before)
}

function subscribe(listener) {
  listeners.add(listener)
  return () => listeners.delete(listener)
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
