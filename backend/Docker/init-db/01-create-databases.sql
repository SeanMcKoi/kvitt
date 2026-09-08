-- Creates one database per microservice. Runs once, only when the
-- postgres data volume is empty (fresh `docker compose up` / after a
-- `docker compose down -v`). Add one CREATE DATABASE line here per new
-- microservice as they're split out of the monolith.
CREATE DATABASE receipt_db;
