CREATE ROLE sentinel_migrator LOGIN PASSWORD 'sentinel_migrator_test';
CREATE ROLE sentinel_app LOGIN PASSWORD 'sentinel_app_test';
CREATE SCHEMA sentinel AUTHORIZATION sentinel_migrator;
GRANT CONNECT ON DATABASE test TO sentinel_migrator, sentinel_app;
GRANT USAGE ON SCHEMA sentinel TO sentinel_app;
