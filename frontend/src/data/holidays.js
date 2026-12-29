import { seedEmployees } from './hrmData'

// Where a holiday can apply.
export const countries = [...new Set(seedEmployees.map((employee) => employee.location.split(', ').at(-1)))].sort()
