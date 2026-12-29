// Sample data. Replace these exports with API responses when the backend exists.

export const TODAY = '2026-12-24'
export const currentUser = { name: 'Joseph John', email: 'joseph@example.com' }

export const months = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec']

// Monthly joiners and leavers, January to December 2026.
export const joined = [310, 298, 342, 325, 318, 356, 340, 331, 348, 352, 366, 403]
export const resigned = [262, 254, 281, 270, 266, 288, 279, 271, 284, 292, 320, 160]
export const headcountLastYear = 7184

// Headcount at the end of each month, worked out from the figures above.
export const headcountByMonth = joined.map((_, month) =>
  joined.slice(0, month + 1).reduce((total, count, index) => total + count - resigned[index], headcountLastYear),
)
export const headcount = headcountByMonth.at(-1)

export const satisfaction = [
  { label: 'Satisfied', count: 6597 },
  { label: 'Not satisfied', count: 1449 },
]

export const workingFormat = [
  { label: 'Office', count: 5029 },
  { label: 'Hybrid', count: 2156 },
  { label: 'Remote', count: 861 },
]

export const employeeStatus = [
  { label: 'Permanent', count: 5873 },
  { label: 'Contract', count: 1529 },
  { label: 'Probation', count: 644 },
]

// name, location, title, department, lead, type, working format, status, start date
const people = [
  ['Eliana Brooks', 'California, USA', 'Product Designer', 'Design', 'Christopher', 'Probation', 'Hybrid', 'Onboarding', '2026-12-21'],
  ['John Michael', 'Ontario, Canada', 'UX Designer', 'Design', 'Donald', 'Contract', 'Remote', 'Offboarding', '2024-02-12'],
  ['Elizabeth Hart', 'California, USA', 'Visual Designer', 'Design', 'Jonathan', 'Permanent', 'Office', 'Active', '2021-06-07'],
  ['Ravi Menon', 'Kochi, India', 'Frontend Engineer', 'Engineering', 'Priya', 'Permanent', 'Hybrid', 'Active', '2022-09-19'],
  ['Sofia Alvarez', 'Madrid, Spain', 'HR Specialist', 'People', 'Christopher', 'Probation', 'Office', 'Onboarding', '2026-12-14'],
  ['Daniel Okafor', 'Lagos, Nigeria', 'Data Analyst', 'Engineering', 'Priya', 'Contract', 'Remote', 'Active', '2025-04-01'],
  ['Hannah Weiss', 'Berlin, Germany', 'Backend Engineer', 'Engineering', 'Priya', 'Permanent', 'Office', 'Active', '2020-03-16'],
  ['Marcus Reid', 'London, UK', 'Account Executive', 'Sales', 'Amelia', 'Permanent', 'Hybrid', 'Active', '2023-01-09'],
  ['Aisha Khan', 'Dubai, UAE', 'Regional Sales Lead', 'Sales', 'Amelia', 'Permanent', 'Office', 'Active', '2019-11-04'],
  ['Tomás Silva', 'Lisbon, Portugal', 'Support Specialist', 'Support', 'Grace', 'Permanent', 'Remote', 'Active', '2022-05-23'],
  ['Mei Tanaka', 'Osaka, Japan', 'Operations Analyst', 'Operations', 'Victor', 'Permanent', 'Office', 'Active', '2021-08-30'],
  ['Noah Fischer', 'Munich, Germany', 'Warehouse Manager', 'Operations', 'Victor', 'Permanent', 'Office', 'Active', '2018-02-05'],
  ['Priyanka Nair', 'Bengaluru, India', 'QA Engineer', 'Engineering', 'Priya', 'Probation', 'Hybrid', 'Active', '2026-10-05'],
  ['Lucas Martin', 'Lyon, France', 'Financial Analyst', 'Finance', 'Helena', 'Permanent', 'Hybrid', 'Active', '2023-07-17'],
  ['Grace Mbeki', 'Cape Town, South Africa', 'Support Team Lead', 'Support', 'Victor', 'Permanent', 'Office', 'Active', '2019-04-22'],
  ['Oliver Stone', 'Texas, USA', 'Logistics Coordinator', 'Operations', 'Victor', 'Contract', 'Office', 'Active', '2025-09-08'],
  ['Ingrid Larsen', 'Oslo, Norway', 'Payroll Manager', 'Finance', 'Helena', 'Permanent', 'Hybrid', 'Active', '2020-10-12'],
  ['Yusuf Demir', 'Istanbul, Türkiye', 'DevOps Engineer', 'Engineering', 'Priya', 'Permanent', 'Remote', 'Active', '2022-01-31'],
  ['Clara Dubois', 'Paris, France', 'Recruiter', 'People', 'Christopher', 'Permanent', 'Hybrid', 'Active', '2023-11-06'],
  ['Ethan Walker', 'Washington, USA', 'Solutions Consultant', 'Sales', 'Amelia', 'Contract', 'Remote', 'Offboarding', '2024-12-02'],
  ['Fatima Zahra', 'Casablanca, Morocco', 'Customer Success Manager', 'Support', 'Grace', 'Permanent', 'Hybrid', 'Active', '2021-02-15'],
  ['Kenji Mori', 'Tokyo, Japan', 'Supply Planner', 'Operations', 'Victor', 'Probation', 'Office', 'Active', '2026-09-14'],
  ['Laura Bianchi', 'Milan, Italy', 'Brand Designer', 'Design', 'Jonathan', 'Permanent', 'Office', 'Active', '2022-03-28'],
  ['Samuel Osei', 'Accra, Ghana', 'Sales Development Rep', 'Sales', 'Amelia', 'Probation', 'Hybrid', 'Onboarding', '2026-12-17'],
]

export const emailFor = (name) =>
  `${name.normalize('NFD').replace(/[^a-z ]/gi, '').trim().toLowerCase().replace(/ +/g, '.')}@example.com`

// Monthly base pay by department, in US dollars.
const basePay = { Engineering: 5900, Design: 5100, Finance: 4900, Sales: 4600, People: 4100, Operations: 3700, Support: 3300 }
const lastDays = { 'John Michael': '2027-01-08', 'Ethan Walker': '2026-12-31' }

const birthdays = [
  '1997-12-29', '1990-03-14', '1988-07-22', '1994-01-08', '1996-10-03', '1992-05-19', '1987-12-11', '1991-08-27',
  '1985-02-06', '1993-11-15', '1990-12-24', '1979-04-30', '1998-06-12', '1992-09-05', '1984-01-19', '1995-03-28',
  '1982-07-09', '1989-10-21', '1993-02-17', '1986-05-02', '1990-08-14', '1997-01-27', '1991-11-30', '1999-04-16',
]

export const seedEmployees = people.map(([name, location, title, department, lead, type, format, status, start], index) => ({
  id: index + 1, name, location, title, department, lead, type, format, status, start,
  email: emailFor(name),
  salary: basePay[department] + ((index * 130) % 600),
  // Annual leave days used this year, before the requests in data/leave.js.
  leaveTaken: start < '2026' ? 12 + (((index + 1) * 5) % 8) : 0,
  lastDay: lastDays[name],
  birthday: birthdays[index],
}))

const unique = (field) => [...new Set(seedEmployees.map((employee) => employee[field]))].sort()
export const departments = unique('department')
export const leads = unique('lead')
export const contractTypes = ['Permanent', 'Contract', 'Probation']
export const workingFormats = ['Office', 'Hybrid', 'Remote']
