-- What each person has of each kind of leave this year, by the same rules as LeaveRules: requests that are waiting
-- count as used, weekends and holidays don't unless the kind counts every day, and leave_taken adds annual leave in 2026.
create view leave_left as
with digits (n) as (values (0), (1), (2), (3), (4), (5), (6), (7), (8), (9)),
offsets (n) as (select a.n + 10 * b.n + 100 * c.n from digits a cross join digits b cross join digits c),
leave_days as (
  select r.employee_id, r.kind, e.country, t.calendar_days, r.from_date + o.n as leave_day
  from leave_requests r
  join employees e on e.id = r.employee_id
  join leaves t on t.name = r.kind
  join offsets o on r.from_date + o.n <= r.to_date
  where r.status <> 'declined'
),
booked as (
  select d.employee_id, d.kind, count(*) as days
  from leave_days d
  where extract(year from d.leave_day) = extract(year from current_date)
    and (d.calendar_days or (extract(isodow from d.leave_day) < 6 and not exists (
      select 1 from holidays h
      where h.country in ('', d.country) and (h.holiday_date = d.leave_day or (h.yearly
        and extract(month from h.holiday_date) = extract(month from d.leave_day)
        and (extract(day from h.holiday_date) = extract(day from d.leave_day)
          -- A yearly 29 February falls on the 28th in a common year.
          or (extract(month from h.holiday_date) = 2 and extract(day from h.holiday_date) = 29
            and extract(day from d.leave_day) = 28 and extract(month from d.leave_day + 1) = 3)))))))
  group by d.employee_id, d.kind
),
totals as (
  select e.id as employee_id, t.name as kind,
    case when extract(year from e.start_date) > extract(year from current_date) then 0
      when t.name = 'Comp off' then coalesce(c.days, 0) else t.days end as allowance,
    coalesce(b.days, 0) + case when t.name = 'Annual leave' and extract(year from current_date) = 2026 then e.leave_taken else 0 end as used
  from employees e
  join leaves t on t.for_gender is null or t.for_gender = e.gender
  left join comp_off c on c.employee_id = e.id and c.leave_year = extract(year from current_date)
  left join booked b on b.employee_id = e.id and b.kind = t.name
)
select employee_id, kind, allowance, used, case when used > allowance then 0 else allowance - used end as days_left from totals;
