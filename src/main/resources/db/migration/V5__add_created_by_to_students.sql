-- Track which tutor created a student account (NULL when the student self-registered)

ALTER TABLE students
    ADD COLUMN IF NOT EXISTS created_by UUID REFERENCES tutors (user_id) ON DELETE SET NULL;

CREATE INDEX IF NOT EXISTS idx_students_created_by ON students (created_by);
