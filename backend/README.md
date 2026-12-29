# Employee HRM backend

Spring Boot 4 and PostgreSQL.

## Run it

Needs Java 21, Maven and PostgreSQL.

1. Create a database called `employee_hrm`.
2. Copy `local.properties.example` to `local.properties` and fill in your PostgreSQL login, and an email and password for the first HR login. Git ignores that file.
3. In this folder, run `mvn spring-boot:run`.

It listens on http://localhost:8081, for this computer only. The first start creates the tables and adds sample data. Set `hrm.sample-data=false` in `application.properties` to start empty.

`mvn test` runs the tests on a temporary in-memory database.

## Logins

- The first start creates one HR login from `local.properties`. You choose your own password when you first sign in, and the one in the file stops working.
- HR gives employees a login from their profile in the app. It shows a temporary password once, which the employee replaces when they sign in.
- Five wrong passwords lock an account for 15 minutes. Sessions end after two hours without use, or when the backend restarts.

## API

Everything except `/api/session` needs a signed-in user. Employees can only read lists, which hold just their own records, and request or cancel their own leave. Changes must send the `HRM_CSRF` cookie's value in an `X-XSRF-TOKEN` header.

| Address | Methods |
| --- | --- |
| `/api/session` | GET, POST to sign in, DELETE to sign out |
| `/api/session/password` | PUT |
| `/api/employees` | GET, POST |
| `/api/employees/{id}` | PUT, DELETE |
| `/api/employees/{id}/login` | GET, POST, DELETE |
| `/api/leave-requests` | GET, POST |
| `/api/leave-requests/{id}` | DELETE |
| `/api/leave-requests/{id}/status` | PUT |
| `/api/holidays` | GET, POST |
| `/api/holidays/{id}` | PUT, DELETE |

Errors come back as `{ "message": "...", "errors": { "field": "..." } }`.

## Changing the tables

Add a new file such as `V2__add_something.sql` to `src/main/resources/db/migration`. Never edit one that has already run.
