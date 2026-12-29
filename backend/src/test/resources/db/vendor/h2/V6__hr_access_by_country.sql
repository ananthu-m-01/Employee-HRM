-- The same change as db/vendor/postgresql/V6, in the words the test database understands.
-- An employee's country is the last part of their location. The database works it out, so it can never disagree.
alter table employees add column country varchar(120) generated always as (trim(regexp_replace(location, '^.*,', '')));
create index employees_country on employees (country, name, id);

-- A login for someone in hr_team. They only reach their own country; the global head, who has none, reaches everyone.
alter table accounts add column hr_lead_id bigint unique references hr_team (id) on delete cascade;
alter table accounts add constraint accounts_hr_lead check (hr_lead_id is null or (role = 'HR' and employee_id is null));
alter table hr_team add constraint hr_team_country_named check (country <> '');
