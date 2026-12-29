-- A made-up company, the same one the web app was designed with.
insert into employees (id, name, email, title, department, lead_name, location, contract_type, working_format, status, start_date, last_day, birthday, salary, leave_taken, gender) values
  (1, 'Eliana Brooks', 'eliana.brooks@example.com', 'Product Designer', 'Design', 'Christopher', 'California, USA', 'Probation', 'Hybrid', 'Onboarding', '2026-12-21', null, '1997-12-29', 5100, 0, 'Female'),
  (2, 'John Michael', 'john.michael@example.com', 'UX Designer', 'Design', 'Donald', 'Ontario, Canada', 'Contract', 'Remote', 'Offboarding', '2024-02-12', '2027-01-08', '1990-03-14', 5230, 12, 'Male'),
  (3, 'Elizabeth Hart', 'elizabeth.hart@example.com', 'Visual Designer', 'Design', 'Jonathan', 'California, USA', 'Permanent', 'Office', 'Active', '2021-06-07', null, '1988-07-22', 5360, 12, 'Female'),
  (4, 'Ravi Menon', 'ravi.menon@example.com', 'Frontend Engineer', 'Engineering', 'Priya', 'Kochi, India', 'Permanent', 'Hybrid', 'Active', '2022-09-19', null, '1994-01-08', 6290, 8, 'Male'),
  (5, 'Sofia Alvarez', 'sofia.alvarez@example.com', 'HR Specialist', 'People', 'Christopher', 'Madrid, Spain', 'Probation', 'Office', 'Onboarding', '2026-12-14', null, '1996-10-03', 4620, 0, 'Female'),
  (6, 'Daniel Okafor', 'daniel.okafor@example.com', 'Data Analyst', 'Engineering', 'Priya', 'Lagos, Nigeria', 'Contract', 'Remote', 'Active', '2025-04-01', null, '1992-05-19', 5950, 12, 'Male'),
  (7, 'Hannah Weiss', 'hannah.weiss@example.com', 'Backend Engineer', 'Engineering', 'Priya', 'Berlin, Germany', 'Permanent', 'Office', 'Active', '2020-03-16', null, '1987-12-11', 6080, 4, 'Female'),
  (8, 'Marcus Reid', 'marcus.reid@example.com', 'Account Executive', 'Sales', 'Amelia', 'London, UK', 'Permanent', 'Hybrid', 'Active', '2023-01-09', null, '1991-08-27', 4910, 12, 'Male'),
  (9, 'Aisha Khan', 'aisha.khan@example.com', 'Regional Sales Lead', 'Sales', 'Amelia', 'Dubai, UAE', 'Permanent', 'Office', 'Active', '2019-11-04', null, '1985-02-06', 5040, 12, 'Female'),
  (10, 'Tomás Silva', 'tomas.silva@example.com', 'Support Specialist', 'Support', 'Grace', 'Lisbon, Portugal', 'Permanent', 'Remote', 'Active', '2022-05-23', null, '1993-11-15', 3870, 12, 'Male'),
  (11, 'Mei Tanaka', 'mei.tanaka@example.com', 'Operations Analyst', 'Operations', 'Victor', 'Osaka, Japan', 'Permanent', 'Office', 'Active', '2021-08-30', null, '1990-12-24', 3800, 12, 'Female'),
  (12, 'Noah Fischer', 'noah.fischer@example.com', 'Warehouse Manager', 'Operations', 'Victor', 'Munich, Germany', 'Permanent', 'Office', 'Active', '2018-02-05', null, '1979-04-30', 3930, 12, 'Male'),
  (13, 'Priyanka Nair', 'priyanka.nair@example.com', 'QA Engineer', 'Engineering', 'Priya', 'Bengaluru, India', 'Probation', 'Hybrid', 'Active', '2026-10-05', null, '1998-06-12', 6260, 0, 'Female'),
  (14, 'Lucas Martin', 'lucas.martin@example.com', 'Financial Analyst', 'Finance', 'Helena', 'Lyon, France', 'Permanent', 'Hybrid', 'Active', '2023-07-17', null, '1992-09-05', 5390, 7, 'Male'),
  (15, 'Grace Mbeki', 'grace.mbeki@example.com', 'Support Team Lead', 'Support', 'Victor', 'Cape Town, South Africa', 'Permanent', 'Office', 'Active', '2019-04-22', null, '1984-01-19', 3320, 12, 'Female'),
  (16, 'Oliver Stone', 'oliver.stone@example.com', 'Logistics Coordinator', 'Operations', 'Victor', 'Texas, USA', 'Contract', 'Office', 'Active', '2025-09-08', null, '1995-03-28', 3850, 12, 'Male'),
  (17, 'Ingrid Larsen', 'ingrid.larsen@example.com', 'Payroll Manager', 'Finance', 'Helena', 'Oslo, Norway', 'Permanent', 'Hybrid', 'Active', '2020-10-12', null, '1982-07-09', 5180, 11, 'Female'),
  (18, 'Yusuf Demir', 'yusuf.demir@example.com', 'DevOps Engineer', 'Engineering', 'Priya', 'Istanbul, Türkiye', 'Permanent', 'Remote', 'Active', '2022-01-31', null, '1989-10-21', 6310, 12, 'Male'),
  (19, 'Clara Dubois', 'clara.dubois@example.com', 'Recruiter', 'People', 'Christopher', 'Paris, France', 'Permanent', 'Hybrid', 'Active', '2023-11-06', null, '1993-02-17', 4640, 10, 'Female'),
  (20, 'Ethan Walker', 'ethan.walker@example.com', 'Solutions Consultant', 'Sales', 'Amelia', 'Washington, USA', 'Contract', 'Remote', 'Offboarding', '2024-12-02', '2026-12-31', '1986-05-02', 4670, 12, 'Male'),
  (21, 'Fatima Zahra', 'fatima.zahra@example.com', 'Customer Success Manager', 'Support', 'Grace', 'Casablanca, Morocco', 'Permanent', 'Hybrid', 'Active', '2021-02-15', null, '1990-08-14', 3500, 12, 'Female'),
  (22, 'Kenji Mori', 'kenji.mori@example.com', 'Supply Planner', 'Operations', 'Victor', 'Tokyo, Japan', 'Probation', 'Office', 'Active', '2026-09-14', null, '1997-01-27', 4030, 0, 'Male'),
  (23, 'Laura Bianchi', 'laura.bianchi@example.com', 'Brand Designer', 'Design', 'Jonathan', 'Milan, Italy', 'Permanent', 'Office', 'Active', '2022-03-28', null, '1991-11-30', 5560, 12, 'Female'),
  (24, 'Samuel Osei', 'samuel.osei@example.com', 'Sales Development Rep', 'Sales', 'Amelia', 'Accra, Ghana', 'Probation', 'Hybrid', 'Onboarding', '2026-12-17', null, '1999-04-16', 5190, 0, 'Male');

insert into leave_requests (id, employee_id, kind, from_date, to_date, status) values
  (1, 4, 'Annual leave', '2026-12-28', '2026-12-31', 'pending'),
  (2, 8, 'Annual leave', '2027-01-04', '2027-01-08', 'pending'),
  (3, 21, 'Unpaid leave', '2026-12-30', '2027-01-05', 'pending'),
  (4, 7, 'Annual leave', '2026-12-21', '2027-01-01', 'approved'),
  (5, 11, 'Sick leave', '2026-12-22', '2026-12-24', 'approved'),
  (6, 14, 'Annual leave', '2026-12-23', '2026-12-30', 'approved'),
  (7, 19, 'Annual leave', '2026-12-24', '2026-12-28', 'approved'),
  (8, 17, 'Annual leave', '2026-12-31', '2027-01-06', 'approved'),
  (9, 12, 'Parental leave', '2026-12-21', '2027-02-12', 'approved');

insert into holidays (id, name, holiday_date, yearly, country) values
  (1, 'New Year’s Day', '2026-01-01', true, ''),
  (2, 'Labour Day', '2026-05-01', true, ''),
  (3, 'Christmas Day', '2026-12-25', true, '');

insert into hr_team (id, name, email, title, country, city, start_date, manager_id, gender) values
  (1, 'Eleanor Ashworth', 'eleanor.ashworth@example.com', 'Global Head of HR', null, 'London', '2012-04-16', null, 'Female'),
  (2, 'Matilda Thornbury', 'matilda.thornbury@example.com', 'HR Lead, Australia', 'Australia', 'Sydney', '2017-02-06', 1, 'Female'),
  (3, 'Thiago Vasconcelos', 'thiago.vasconcelos@example.com', 'HR Lead, Brazil', 'Brazil', 'São Paulo', '2019-08-12', 1, 'Male'),
  (4, 'Genevieve Tremblay', 'genevieve.tremblay@example.com', 'HR Lead, Canada', 'Canada', 'Toronto', '2016-05-16', 1, 'Female'),
  (5, 'Camille Rousselet', 'camille.rousselet@example.com', 'HR Lead, France', 'France', 'Paris', '2018-09-03', 1, 'Female'),
  (6, 'Annika Lindemann', 'annika.lindemann@example.com', 'HR Lead, Germany', 'Germany', 'Berlin', '2015-11-02', 1, 'Female'),
  (7, 'Abena Asantewaa', 'abena.asantewaa@example.com', 'HR Lead, Ghana', 'Ghana', 'Accra', '2021-03-15', 1, 'Female'),
  (8, 'Vasudha Ramanathan', 'vasudha.ramanathan@example.com', 'HR Lead, India', 'India', 'Bengaluru', '2014-07-14', 1, 'Female'),
  (9, 'Niamh Gallagher', 'niamh.gallagher@example.com', 'HR Lead, Ireland', 'Ireland', 'Dublin', '2018-01-22', 1, 'Female'),
  (10, 'Lorenzo Bellandi', 'lorenzo.bellandi@example.com', 'HR Lead, Italy', 'Italy', 'Milan', '2020-10-05', 1, 'Male'),
  (11, 'Haruka Miyazawa', 'haruka.miyazawa@example.com', 'HR Lead, Japan', 'Japan', 'Tokyo', '2017-04-03', 1, 'Female'),
  (12, 'Salma Benkirane', 'salma.benkirane@example.com', 'HR Lead, Morocco', 'Morocco', 'Casablanca', '2022-02-07', 1, 'Female'),
  (13, 'Chinedu Obiakor', 'chinedu.obiakor@example.com', 'HR Lead, Nigeria', 'Nigeria', 'Lagos', '2020-06-15', 1, 'Male'),
  (14, 'Ingrid Solheim', 'ingrid.solheim@example.com', 'HR Lead, Norway', 'Norway', 'Oslo', '2019-01-14', 1, 'Female'),
  (15, 'Katarzyna Zawadzka', 'katarzyna.zawadzka@example.com', 'HR Lead, Poland', 'Poland', 'Warsaw', '2018-06-04', 1, 'Female'),
  (16, 'Mafalda Figueiredo', 'mafalda.figueiredo@example.com', 'HR Lead, Portugal', 'Portugal', 'Lisbon', '2021-09-13', 1, 'Female'),
  (17, 'Hui Min Teoh', 'hui.min.teoh@example.com', 'HR Lead, Singapore', 'Singapore', 'Singapore', '2016-10-17', 1, 'Female'),
  (18, 'Thandiwe Mokoena', 'thandiwe.mokoena@example.com', 'HR Lead, South Africa', 'South Africa', 'Cape Town', '2020-03-02', 1, 'Female'),
  (19, 'Carmen Villanueva', 'carmen.villanueva@example.com', 'HR Lead, Spain', 'Spain', 'Madrid', '2017-09-11', 1, 'Female'),
  (20, 'Emre Yildirim', 'emre.yildirim@example.com', 'HR Lead, Türkiye', 'Türkiye', 'Istanbul', '2021-05-10', 1, 'Male'),
  (21, 'Noura Al Suwaidi', 'noura.al.suwaidi@example.com', 'HR Lead, UAE', 'UAE', 'Dubai', '2019-04-07', 1, 'Female'),
  (22, 'Harriet Pemberton', 'harriet.pemberton@example.com', 'HR Lead, UK', 'UK', 'London', '2015-03-09', 1, 'Female'),
  (23, 'Marcus Whitfield', 'marcus.whitfield@example.com', 'HR Lead, USA', 'USA', 'Seattle', '2014-10-20', 1, 'Male');

-- They are employees too. The head works from the UK.
insert into employees (id, name, email, title, department, lead_name, location, contract_type, working_format, status, start_date, salary, leave_taken, gender)
select id + 24, name, email, title, 'People', case when manager_id is null then 'Christopher' else 'Eleanor' end, city || ', ' || coalesce(country, 'UK'),
  'Permanent', 'Hybrid', 'Active', start_date, case when manager_id is null then 16000 else 9000 end, 0, gender
from hr_team;
update hr_team set employee_id = id + 24;

-- The rows above set their own ids, so continue counting after them.
alter table employees alter column id restart with 48;
alter table leave_requests alter column id restart with 10;
alter table holidays alter column id restart with 4;
alter table hr_team alter column id restart with 24;
