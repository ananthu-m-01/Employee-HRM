-- Made-up attendance for everyone on the weekdays from 1 to 29 December 2026, leaving out holidays in their
-- country and approved leave. The roll is the one in SampleAttendance, so profiles and reports agree with it.
insert into attendance (employee_id, work_date, check_in, check_out)
select id, work_date,
  case when roll < 214748365 then null
    when roll < 730144441 then time '09:21' + mod(pick, 70) * interval '1' minute
    else time '08:40' + mod(pick, 41) * interval '1' minute end,
  case when roll < 214748365 then null else time '18:00' + mod(pick / 100, 46) * interval '1' minute end
from (
  select id, work_date, roll, mod(roll * 1664525 + 1013904223, 4294967296) / 1000 pick from (
    select id, work_date, mod(roll_2 * 1664525 + 1013904223, 4294967296) roll from (
      select id, work_date, mod(roll_1 * 1664525 + 1013904223, 4294967296) roll_2 from (
        select e.id, d.work_date, mod((e.id * 7919 + d.day_number) * 1664525 + 1013904223, 4294967296) roll_1
        from (values (date '2026-12-01', 20788), (date '2026-12-02', 20789), (date '2026-12-03', 20790), (date '2026-12-04', 20791), (date '2026-12-07', 20794), (date '2026-12-08', 20795), (date '2026-12-09', 20796), (date '2026-12-10', 20797), (date '2026-12-11', 20798), (date '2026-12-14', 20801), (date '2026-12-15', 20802), (date '2026-12-16', 20803), (date '2026-12-17', 20804), (date '2026-12-18', 20805), (date '2026-12-21', 20808), (date '2026-12-22', 20809), (date '2026-12-23', 20810), (date '2026-12-24', 20811), (date '2026-12-25', 20812), (date '2026-12-28', 20815), (date '2026-12-29', 20816)) d (work_date, day_number)
        join employees e on e.start_date <= d.work_date and (e.last_day is null or e.last_day >= d.work_date)
        left join (
          select distinct c.country, w.work_date
          from (select distinct country from employees) c
          cross join (values (date '2026-12-01'), (date '2026-12-02'), (date '2026-12-03'), (date '2026-12-04'), (date '2026-12-07'), (date '2026-12-08'), (date '2026-12-09'), (date '2026-12-10'), (date '2026-12-11'), (date '2026-12-14'), (date '2026-12-15'), (date '2026-12-16'), (date '2026-12-17'), (date '2026-12-18'), (date '2026-12-21'), (date '2026-12-22'), (date '2026-12-23'), (date '2026-12-24'), (date '2026-12-25'), (date '2026-12-28'), (date '2026-12-29')) w (work_date)
          join holidays h on h.country in ('', c.country) and (h.holiday_date = w.work_date
            or (h.yearly and extract(month from h.holiday_date) = extract(month from w.work_date) and extract(day from h.holiday_date) = extract(day from w.work_date)))
        ) off on off.country = e.country and off.work_date = d.work_date
        left join (
          select distinct r.employee_id, w.work_date
          from leave_requests r join (values (date '2026-12-01'), (date '2026-12-02'), (date '2026-12-03'), (date '2026-12-04'), (date '2026-12-07'), (date '2026-12-08'), (date '2026-12-09'), (date '2026-12-10'), (date '2026-12-11'), (date '2026-12-14'), (date '2026-12-15'), (date '2026-12-16'), (date '2026-12-17'), (date '2026-12-18'), (date '2026-12-21'), (date '2026-12-22'), (date '2026-12-23'), (date '2026-12-24'), (date '2026-12-25'), (date '2026-12-28'), (date '2026-12-29')) w (work_date) on w.work_date between r.from_date and r.to_date
          where r.status = 'approved'
        ) away on away.employee_id = e.id and away.work_date = d.work_date
        where off.work_date is null and away.work_date is null
      ) a
    ) b
  ) c
) x
order by work_date, id;
