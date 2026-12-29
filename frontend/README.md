# Employee HRM frontend

React 19 and Vite, with hand-written CSS and SVG charts.

## Run it

Needs Node.js ^20.19.0 || >=22.12.0, and the [backend](../backend/README.md) running.

```sh
npm install
npm run dev
```

Then open http://localhost:5173.

| Command | What it does |
| --- | --- |
| `npm run dev` | Starts the development server |
| `npm run build` | Builds the site into `dist` |
| `npm run preview` | Serves the built site |
| `npm run lint` | Checks the code with Oxlint |

## Pages

- **Overview:** headcount, attendance, satisfaction and leave to review
- **Employees:** search, add, edit and offboard people
- **Attendance:** trends by day, week, month, quarter and year
- **Leave:** requests, approvals and who's away
- **Calendar:** leave, public holidays, birthdays, joiners and leavers
- **Payroll:** monthly cost and cost by team
- **Reports:** six reports with CSV export
- **Settings:** light and dark mode, and changing your password

Employees see only My profile, Leave and Settings.

## Where things are

| Folder | Contents |
| --- | --- |
| `src/pages` | One file per page |
| `src/components` | Shared pieces such as forms, charts and panels |
| `src/data` | Sample data and the figures worked out from it |
| `src/lib` | Saving, sign-in, routing, dates, leave rules and theme |

## Data

Employees, leave and holidays come from the backend. `src/lib/store.js` loads and saves them, and Vite passes `/api` on to port 8081.

Headcount, joiners and leavers are counted from the saved employees, up to today. Attendance, satisfaction, average leave taken and the Payroll page are still made-up figures in `src/data`.
