import Status from '../components/Status'
import { longDate, money, number, percent, plural } from './format'

// How to write a value, by the type the backend gives its column.
export const show = {
  date: longDate,
  money,
  number,
  decimal: (value) => value.toFixed(1),
  percent: (value) => percent(value, 1),
  days: (value) => plural(value, 'day'),
  status: (value) => <Status>{value}</Status>,
}
