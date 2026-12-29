-- The same change as db/vendor/postgresql/V7. The test database can only replace a check along with its column.
-- The most of each kind of leave one person can take in a year.
create table leaves (
  id integer primary key,
  name varchar(40) not null unique,
  days integer not null check (days >= 0),
  -- Only offered to employees of this gender. Empty means everyone.
  for_gender varchar(10) check (for_gender in ('Male', 'Female')),
  -- Weekends and holidays count too. 182 days of maternity leave is 26 weeks.
  calendar_days boolean default false not null
);
insert into leaves (id, name, days, for_gender, calendar_days) values
  (1, 'Comp off', 0, null, false),
  (2, 'Annual leave', 12, null, false),
  (3, 'Casual leave', 6, null, false),
  (4, 'Optional holiday', 3, null, false),
  (5, 'Paternity leave', 2, 'Male', false),
  (6, 'Maternity leave', 182, 'Female', true),
  (7, 'Sick leave', 5, null, false),
  (8, 'Special occasion leave', 2, null, false);

-- Comp off is earned, so HR sets it for each person and year. Nobody has any until then.
create table comp_off (
  employee_id bigint not null references employees (id) on delete cascade,
  leave_year integer not null,
  days integer not null check (days between 0 and 366),
  primary key (employee_id, leave_year)
);

-- Decides between paternity and maternity leave.
alter table employees add column gender varchar(10);
alter table employees add constraint employees_gender check (gender in ('Male', 'Female'));

-- Parental leave is no longer offered, but requests already made keep it. Unpaid leave has no yearly limit.
alter table leave_requests drop column kind;
alter table leave_requests add column kind varchar(40) not null;
alter table leave_requests add constraint leave_requests_kind_check check (kind in ('Comp off', 'Annual leave', 'Casual leave', 'Optional holiday', 'Paternity leave', 'Maternity leave', 'Sick leave', 'Special occasion leave', 'Unpaid leave', 'Parental leave'));
