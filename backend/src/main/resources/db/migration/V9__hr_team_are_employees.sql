-- The HR team are employees too, so they can take leave. Their login keeps its country limit.
alter table hr_team add column employee_id bigint unique references employees (id) on delete set null;
alter table accounts drop constraint accounts_hr_lead;
alter table accounts add constraint accounts_hr_lead check (hr_lead_id is null or role = 'HR');
