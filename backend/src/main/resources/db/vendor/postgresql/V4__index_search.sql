-- Finds text anywhere inside a word without reading every row. Only PostgreSQL has this,
-- so it is kept apart from the changes the tests also run.
create extension if not exists pg_trgm;
create index employees_name_search on employees using gin (lower(name) gin_trgm_ops);
create index employees_title_search on employees using gin (lower(title) gin_trgm_ops);
create index employees_location_search on employees using gin (lower(location) gin_trgm_ops);
create index employees_lead_search on employees using gin (lower(lead_name) gin_trgm_ops);
