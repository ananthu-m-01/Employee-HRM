-- One row for each day someone should have worked. No check-in means they were absent. The normal shift is
-- 09:00 to 18:00, and checking in after 09:20 is late. The database works the status out, so it can never disagree.
create table attendance (
  employee_id bigint not null references employees (id) on delete cascade,
  work_date date not null,
  check_in time,
  check_out time,
  status varchar(10) generated always as (case when check_in is null then 'Absent' when check_in > time '09:20' then 'Late' else 'On time' end) stored,
  primary key (work_date, employee_id),
  check (check_out is null or (check_in is not null and check_out > check_in))
);
create index attendance_employee on attendance (employee_id);
