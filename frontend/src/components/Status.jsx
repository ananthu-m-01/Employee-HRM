const tones = { Active: 'good', Approved: 'good', Onboarding: 'info', Offboarding: 'warn', Declined: 'bad', Pending: 'warn', 'On time': 'good', Late: 'warn', Absent: 'bad', 'On leave': 'info', 'Half day': 'info' }

export default function Status({ children }) {
  return <span className={`status status-${tones[children]}`}>{children}</span>
}
