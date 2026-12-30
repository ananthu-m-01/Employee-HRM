-- When each login was made. Nobody is marked absent for a day before they could check in.
-- Logins that are already here count from now.
alter table accounts add column created_at timestamp with time zone default current_timestamp not null;
