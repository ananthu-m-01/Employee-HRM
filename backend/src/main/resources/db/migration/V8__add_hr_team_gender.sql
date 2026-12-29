-- Decides between paternity and maternity leave for the HR team too.
alter table hr_team add column gender varchar(10);
alter table hr_team add constraint hr_team_gender check (gender in ('Male', 'Female'));
