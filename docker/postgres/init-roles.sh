#!/bin/sh
set -eu

psql --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" --set=ON_ERROR_STOP=1 \
  --set=migration_username="$DB_MIGRATION_USERNAME" \
  --set=migration_password="$DB_MIGRATION_PASSWORD" \
  --set=app_username="$DB_USERNAME" \
  --set=app_password="$DB_PASSWORD" <<'SQL'
CREATE ROLE :"migration_username" LOGIN PASSWORD :'migration_password';
CREATE ROLE :"app_username" LOGIN PASSWORD :'app_password';
CREATE SCHEMA sentinel AUTHORIZATION :"migration_username";
GRANT CONNECT ON DATABASE sentinel_soc TO :"migration_username", :"app_username";
GRANT USAGE ON SCHEMA sentinel TO :"app_username";
ALTER DEFAULT PRIVILEGES FOR ROLE :"migration_username" IN SCHEMA sentinel
  GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO :"app_username";
ALTER DEFAULT PRIVILEGES FOR ROLE :"migration_username" IN SCHEMA sentinel
  GRANT USAGE, SELECT, UPDATE ON SEQUENCES TO :"app_username";
SQL
