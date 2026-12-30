# Employee HRM backend

Spring Boot 4 and PostgreSQL.

## Run it

Needs Java 21, Maven and PostgreSQL.

1. Create a database called `employee_hrm`.
2. Copy `local.properties.example` to `local.properties` and fill in your PostgreSQL login, and an email and password for the first HR login. Git ignores that file.
3. In this folder, run `mvn spring-boot:run`.

It listens on http://localhost:8081, for this computer only. The first start creates the tables and adds sample data. Set `hrm.sample-data=false` in `application.properties` to start empty.

`mvn test` runs the tests on a temporary in-memory database.

## How the code is arranged

The code follows MVC, in `src/main/java/com/employeehrm`. The React app is the view. A request goes down this list and the answer comes back up:

| Folder | What it does | Look here when |
| --- | --- | --- |
| `security` | Sign-in checks, who may use which address, request limits, the audit log | You get a 401, 403, 413 or 429 |
| `controller` | Matches each web address to a service. No rules here | An address or parameter is wrong |
| `service` | The rules and calculations, such as leave balances and reports | You get a 400, or a wrong number |
| `repository` | Everything that reads or writes PostgreSQL | Data is missing, or a query is slow |
| `model` | One class for each main table | A column changes |
| `dto` | What is sent to and from the app, with the form checks | A field is missing or refused |
| `exception` | Turns errors into messages the app can show | An error message is wrong |
| `config` | What runs once at startup: sample data, the first HR login and the HR team's logins | The first start goes wrong |

For example, requesting leave goes through `LeaveController`, `LeaveService` (which asks `LeaveRules`), then `LeaveRepository`.

## Logins

- The first start creates one HR login from `local.properties`. You choose your own password when you first sign in, and the one in the file stops working.
- HR gives employees a login from their profile in the app. It shows a temporary password once, which the employee replaces when they sign in.
- Everyone in `hr_team` is an employee too (`employee_id`), so they can take leave.
- HR logins for `hr_team` only reach the country in their row; the global head has none, and reaches everyone. An employee's country is the last part of their location. To make logins for anyone in the team without one, stop the backend and run `mvn spring-boot:run "-Dspring-boot.run.arguments=--hrm.hr-logins-file=../private/hr-logins.csv"`. Hand out the temporary passwords in that file, then delete it.
- Logins stop working after the employee's last working day, by the server's date. Cancelling the offboarding or moving the date brings them back.
- Five wrong passwords lock an account for 15 minutes. Sessions end after two hours without use. They are kept in the database, so restarting the backend signs nobody out and several servers can share them.

## Leave

The `leaves` table holds the most of each kind one person can take in a year. Paternity leave is only for men and maternity leave only for women, by the `gender` on their record. Maternity leave counts every day, so 182 is 26 weeks; the others count working days. Comp off starts at zero, and HR sets it for each person and year (`comp_off`). Unpaid leave has no limit. Nobody can approve their own leave or set their own comp off, and HR for one country can't do either for other people in HR, so the leads' requests go to HR for all countries.

## Questions in plain English

HR can ask things like "Who in India has more than 10 leave days left?" on the Ask page.

1. `ClaudeReader` sends Claude the question, today's date and the names of the countries and departments. No employee's record is ever sent, though a name typed in a question is.
2. Claude sends back a `QuestionPlan`: which of the fields in `Field` to look at, and with what values. It never writes SQL.
3. `QuestionQuery` checks the plan and writes the `SELECT`. HR for one country is always held to that country here, whatever the plan says.
4. `QuestionRepository` runs it in a read-only transaction, and the app shows the rows and the query.

Leave left comes from the `leave_left` view, which follows the same rules as `LeaveRules`. Change both together.

It needs a Claude API key from https://platform.claude.com: put it in `local.properties` as `hrm.ai.key`, or set `ANTHROPIC_API_KEY`, or run `ant auth login` (ant CLI: https://platform.claude.com/docs/en/cli-sdks-libraries/cli/quickstart). Each question costs a little, so one person can ask 10 a minute (`hrm.limits.questions`). Without a key everything else works, and the Ask page says it isn't set up.

## API

Everything except `/api/session` needs a signed-in user. Employees only ever see their own records, and request or cancel their own leave. HR for one country gets a 404 for anyone outside it, and a 403 for `/api/hr-team` and changes to holidays. Changes must send the `HRM_CSRF` cookie's value in an `X-XSRF-TOKEN` header.

| Address | Methods |
| --- | --- |
| `/api/session` | GET, POST to sign in, DELETE to sign out |
| `/api/session/password` | PUT |
| `/api/employees` | GET with `q`, `department`, `type`, `sort`, `descending`, `limit`; POST |
| `/api/employees/summary` | GET |
| `/api/employees/{id}` | GET, PUT, DELETE |
| `/api/employees/{id}/login` | GET, POST, DELETE |
| `/api/leave-requests` | GET, POST |
| `/api/leave-requests/{id}` | DELETE |
| `/api/leave-requests/{id}/status` | PUT |
| `/api/leaves` | GET with `employeeId`, `year`: your own leave, or for HR an employee's: the total, taken and left for each kind |
| `/api/leaves/comp-off` | PUT, HR only |
| `/api/holidays` | GET (everywhere, plus the countries you cover, or your own), POST |
| `/api/holidays/{id}` | PUT, DELETE |
| `/api/hr-team` | GET, who runs HR in each country |
| `/api/attendance?date&q&status&limit` | GET, check-in and check-out times for a day (HR only). Checking in after 09:20 is late |
| `/api/attendance/today` | GET, your own times today and the seconds worked so far |
| `/api/attendance/check-in`, `/api/attendance/check-out` | POST with no body, any number of times a day. Under 6 hours in total is a half day. The time is the server's, in the time zone of your location (`TimeZones`) |
| `/api/calendar?from&to` | GET, counts per day |
| `/api/calendar/{day}` | GET, the people on that day |
| `/api/reports/{report}` | GET with `department`, `from`, `to`, `limit` |
| `/api/reports/{report}/file` | GET, everything as a CSV file |
| `/api/questions` | POST `{ "question": "..." }`, HR only. The answer from the records, with the query used |
| `/actuator/health/readiness` | GET, whether this server can take requests |

Errors come back as `{ "message": "...", "errors": { "field": "..." } }`.

## Staying quick and safe

- Lists are searched, sorted and counted in PostgreSQL, and never send more than 1,000 rows at once.
- Each address can make 20 sign-in attempts and 600 requests a minute (`hrm.limits.*`). Each server counts separately. Request bodies are limited to 64 KB.
- Every hour, people with an employee login are marked absent for working days that ended without a check-in, going back 31 days. Weekends, their country's holidays, approved leave and days before they had a login are left out, and leave approved later takes the absence back (`AbsenceService`, `hrm.mark-absences`).
- Every change and every exported file is recorded in the `audit_log` table, with who did it and when.
- `scripts/backup.ps1` saves a copy of the database to `backups/` and keeps the newest 14. Run it with `powershell -ExecutionPolicy Bypass -File scripts/backup.ps1`. To restore one, create an empty database and run `pg_restore -d <database> <file>`. The files hold everyone's records, so keep them private, and keep a copy on another computer.

## Changing the tables

Add a new file such as `V2__add_something.sql` to `src/main/resources/db/migration`. Anything only PostgreSQL understands goes in `src/main/resources/db/vendor/postgresql`; both folders share one run of numbers. Never edit one that has already run.
