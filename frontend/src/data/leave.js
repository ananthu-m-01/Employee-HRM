// Sample leave requests. `employeeId` points at data/hrmData.js.
export const seedRequests = [
  { id: 1, employeeId: 4, kind: 'Annual leave', from: '2026-12-28', to: '2026-12-31', status: 'pending' },
  { id: 2, employeeId: 8, kind: 'Annual leave', from: '2027-01-04', to: '2027-01-08', status: 'pending' },
  { id: 3, employeeId: 21, kind: 'Unpaid leave', from: '2026-12-30', to: '2027-01-05', status: 'pending' },
  { id: 4, employeeId: 7, kind: 'Annual leave', from: '2026-12-21', to: '2027-01-01', status: 'approved' },
  { id: 5, employeeId: 11, kind: 'Sick leave', from: '2026-12-22', to: '2026-12-24', status: 'approved' },
  { id: 6, employeeId: 14, kind: 'Annual leave', from: '2026-12-23', to: '2026-12-30', status: 'approved' },
  { id: 7, employeeId: 19, kind: 'Annual leave', from: '2026-12-24', to: '2026-12-28', status: 'approved' },
  { id: 8, employeeId: 17, kind: 'Annual leave', from: '2026-12-31', to: '2027-01-06', status: 'approved' },
  { id: 9, employeeId: 12, kind: 'Parental leave', from: '2026-12-21', to: '2027-02-12', status: 'approved' },
]

// Average working days taken per employee in 2026.
export const leaveTaken = [
  { label: 'Annual leave', days: 17.4 },
  { label: 'Sick leave', days: 5.1 },
  { label: 'Parental leave', days: 2.3 },
  { label: 'Unpaid leave', days: 0.6 },
]
