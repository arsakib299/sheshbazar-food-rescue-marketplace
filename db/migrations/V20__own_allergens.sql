-- V20: sellers can type their own entries under "Contains" (e.g. sesame). They are stored in the same list as
-- "+Sesame", so the column needs more room. Only widens three columns; no row changes; safe to run more than once.
USE sheshbazar;

ALTER TABLE products MODIFY dietary_tags VARCHAR(300) NULL;
ALTER TABLE listings MODIFY dietary_tags VARCHAR(300) NULL;
ALTER TABLE box_schedules MODIFY dietary_tags VARCHAR(300) NULL;
