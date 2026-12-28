-- Gives the API a user that owns only its own database. Runs at every start and changes nothing when all is in place.
-- The administrator (mlconf) can read files and run programs on the database server. The API never uses it.
\set ON_ERROR_STOP on
\getenv app_password MLCONF_APP_DB_PASSWORD

select 'create role mlconf_app' where not exists (select from pg_roles where rolname = 'mlconf_app') \gexec
alter role mlconf_app login nosuperuser nocreatedb nocreaterole noreplication password :'app_password';

revoke all on database mlconf from public;
alter database mlconf owner to mlconf_app;
alter schema public owner to mlconf_app;

-- Data created before this user existed.
select format('alter table %I.%I owner to mlconf_app', schemaname, tablename)
from pg_tables where schemaname = 'public' \gexec
