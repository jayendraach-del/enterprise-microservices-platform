-- Run with psql on both new and existing volumes.
SELECT format('CREATE DATABASE %I', db_name)
FROM (VALUES ('customer_db'), ('product_db'), ('order_db'), ('inventory_db')) AS required(db_name)
WHERE NOT EXISTS (SELECT 1 FROM pg_database WHERE datname = db_name)
\gexec
