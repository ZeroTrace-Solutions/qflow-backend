-- Add duration_seconds column to exams for second-level exam timer precision
-- while preserving duration_mins for backward compatibility.

ALTER TABLE exams
    ADD COLUMN IF NOT EXISTS duration_seconds INT;

UPDATE exams
SET duration_seconds = duration_mins * 60
WHERE duration_seconds IS NULL
  AND duration_mins IS NOT NULL;
