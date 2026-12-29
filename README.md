# Employee HRM

A web app for managing employees, leave, attendance and payroll.

| Folder | What it is |
| --- | --- |
| [`frontend`](frontend) | The React web app |
| [`backend`](backend) | The Spring Boot API and PostgreSQL database |
| [`gateway`](gateway) | A small load balancer, for running more than one backend server |

## Run it

1. Set up and start the [backend](backend/README.md).
2. Start the [frontend](frontend/README.md) and open http://localhost:5173.

## Run several backend servers

1. Build the web app: `npm run build` in `frontend`.
2. In `backend`, run `mvn spring-boot:run` in one terminal, and `mvn spring-boot:run "-Dspring-boot.run.arguments=--server.port=8083"` in another.
3. Run `node gateway/server.mjs` and open http://127.0.0.1:8100.

The gateway sends each request to the least busy server and skips one that stops answering until it is healthy again. Set `BACKENDS` (a list such as `127.0.0.1:8081,127.0.0.1:8083`) and `PORT` to change where it looks and listens. All the servers share one PostgreSQL database, so that still needs its own backups.

## Who can do what

| Role | Access |
| --- | --- |
| HR, all countries | Everyone's records, pay and leave, plus holidays, reports, logins and the HR team |
| HR, one country | The same for the people in that country, except holidays, the HR team and giving anyone HR access |
| Employee | Their own profile, pay and leave, and requesting leave |

The backend enforces this. It only accepts connections from your own computer; put it behind HTTPS before opening it to anyone else.
