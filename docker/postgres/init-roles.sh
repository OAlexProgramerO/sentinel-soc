#!/bin/sh
set -eu

psql --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" --set=ON_ERROR_STOP=1 \
  --set=migration_username="$DB_MIGRATION_USERNAME" \
  --set=migration_password="$DB_MIGRATION_PASSWORD" \
  --set=app_username="$DB_USERNAME" \
  --set=app_password="$DB_PASSWORD" <<'SQL'
CREATE ROLE sentinel_runtime NOLOGIN;
CREATE ROLE :"migration_username" LOGIN PASSWORD :'migration_password';
CREATE ROLE :"app_username" LOGIN PASSWORD :'app_password';
GRANT sentinel_runtime TO :"app_username";
CREATE SCHEMA sentinel AUTHORIZATION :"migration_username";
GRANT CONNECT ON DATABASE sentinel_soc TO :"migration_username", sentinel_runtime;
GRANT USAGE ON SCHEMA sentinel TO sentinel_runtime;
ALTER DEFAULT PRIVILEGES FOR ROLE :"migration_username" IN SCHEMA sentinel
  GRANT SELECT, INSERT, UPDATE ON TABLES TO sentinel_runtime;
ALTER DEFAULT PRIVILEGES FOR ROLE :"migration_username" IN SCHEMA sentinel
  GRANT USAGE, SELECT, UPDATE ON SEQUENCES TO sentinel_runtime;
SQL
