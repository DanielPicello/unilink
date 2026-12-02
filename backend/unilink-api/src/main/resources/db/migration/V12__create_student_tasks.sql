CREATE TABLE student_tasks
(
    id                    UUID PRIMARY KEY      DEFAULT gen_random_uuid(),

    student_id            UUID         NOT NULL,

    title                 VARCHAR(180) NOT NULL,
    description           TEXT,

    task_type             VARCHAR(20)  NOT NULL DEFAULT 'PERSONAL',
    status                VARCHAR(20)  NOT NULL DEFAULT 'TODO',
    priority              VARCHAR(20)  NOT NULL DEFAULT 'MEDIUM',

    subject_name          VARCHAR(120),
    linked_teacher_id     UUID,
    external_teacher_name VARCHAR(150),

    due_at                TIMESTAMPTZ,
    completed_at          TIMESTAMPTZ,

    created_at            TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at            TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_student_tasks_student
        FOREIGN KEY (student_id)
            REFERENCES student_profiles (user_id)
            ON DELETE CASCADE,

    CONSTRAINT fk_student_tasks_linked_teacher
        FOREIGN KEY (linked_teacher_id)
            REFERENCES teacher_profiles (user_id)
            ON DELETE SET NULL,

    CONSTRAINT chk_student_tasks_title
        CHECK (LENGTH(TRIM(title)) > 0),

    CONSTRAINT chk_student_tasks_type
        CHECK (task_type IN ('PERSONAL', 'STUDY')),

    CONSTRAINT chk_student_tasks_status
        CHECK (status IN ('TODO', 'IN_PROGRESS', 'DONE')),

    CONSTRAINT chk_student_tasks_priority
        CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH')),

    CONSTRAINT chk_student_tasks_teacher_source
        CHECK (
            linked_teacher_id IS NULL
                OR external_teacher_name IS NULL
            ),

    CONSTRAINT chk_student_tasks_personal
        CHECK (
            task_type <> 'PERSONAL'
                OR (
                subject_name IS NULL
                    AND linked_teacher_id IS NULL
                    AND external_teacher_name IS NULL
                )
            ),

    CONSTRAINT chk_student_tasks_completion
        CHECK (
            (status = 'DONE' AND completed_at IS NOT NULL)
                OR
            (status <> 'DONE' AND completed_at IS NULL)
            )
);

CREATE INDEX idx_student_tasks_student_status
    ON student_tasks (student_id, status);

CREATE INDEX idx_student_tasks_student_due_at
    ON student_tasks (student_id, due_at);

CREATE INDEX idx_student_tasks_student_created_at
    ON student_tasks (student_id, created_at DESC);

CREATE INDEX idx_student_tasks_student_type
    ON student_tasks (student_id, task_type);
