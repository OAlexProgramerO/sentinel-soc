CREATE ROLE sentinel_runtime NOLOGIN;
CREATE ROLE sentinel_migrator LOGIN PASSWORD 'sentinel_migrator_test';
CREATE ROLE sentinel_app LOGIN PASSWORD 'sentinel_app_test';
GRANT sentinel_runtime TO sentinel_app;
CREATE SCHEMA sentinel AUTHORIZATION sentinel_migrator;
GRANT CONNECT ON DATABASE test TO sentinel_migrator, sentinel_runtime;
GRANT USAGE ON SCHEMA sentinel TO sentinel_runtime;
ALTER DEFAULT PRIVILEGES FOR ROLE sentinel_migrator IN SCHEMA sentinel
    GRANT SELECT, INSERT, UPDATE ON TABLES TO sentinel_runtime;
ALTER DEFAULT PRIVILEGES FOR ROLE sentinel_migrator IN SCHEMA sentinel
    GRANT USAGE, SELECT, UPDATE ON SEQUENCES TO sentinel_runtime;
