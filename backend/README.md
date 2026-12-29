# Employee HRM backend

Spring Boot 4 and PostgreSQL.

## Run it

Needs Java 21, Maven and PostgreSQL.

1. Create a database called `employee_hrm`.
2. Copy `local.properties.example` to `local.properties` and fill in your PostgreSQL login. Git ignores that file.
3. In this folder, run `mvn spring-boot:run`.

It listens on http://localhost:8081, for this computer only. The first start creates the tables and adds sample data. Set `hrm.sample-data=false` in `application.properties` to start empty.

`mvn test` runs the tests on a temporary in-memory database.

## API

| Address | Methods |
| --- | --- |
| `/api/employees` | GET, POST |
| `/api/employees/{id}` | PUT, DELETE |
| `/api/leave-requests` | GET, POST |
| `/api/leave-requests/{id}` | DELETE |
| `/api/leave-requests/{id}/status` | PUT |
| `/api/holidays` | GET, POST |
| `/api/holidays/{id}` | PUT, DELETE |

Errors come back as `{ "message": "...", "errors": { "field": "..." } }`.

## Changing the tables

Add a new file such as `V2__add_something.sql` to `src/main/resources/db/migration`. Never edit one that has already run.
