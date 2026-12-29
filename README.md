# Employee HRM

A web app for managing employees, leave, attendance and payroll.

| Folder | What it is |
| --- | --- |
| [`frontend`](frontend) | The React web app |
| [`backend`](backend) | The Spring Boot API and PostgreSQL database |

## Run it

1. Set up and start the [backend](backend/README.md).
2. Start the [frontend](frontend/README.md) and open http://localhost:5173.

## Who can do what

| Role | Access |
| --- | --- |
| HR | Everyone's records, pay and leave, plus holidays, reports and logins |
| Employee | Their own profile, pay and leave, and requesting leave |

The backend enforces this. It only accepts connections from your own computer; put it behind HTTPS before opening it to anyone else.
