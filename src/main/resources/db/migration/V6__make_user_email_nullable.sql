-- Allow students to register or be created without an email address.
-- PostgreSQL UNIQUE constraints permit multiple NULL values while keeping non-null emails unique.

ALTER TABLE users
    ALTER COLUMN email DROP NOT NULL;
