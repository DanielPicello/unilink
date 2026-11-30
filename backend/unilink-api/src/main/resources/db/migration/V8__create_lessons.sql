CREATE EXTENSION IF NOT EXISTS btree_gist;

CREATE TABLE lessons (
     id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

     student_id UUID NOT NULL,
     teacher_id UUID NOT NULL,

     teacher_subject_id UUID,
     subject_name VARCHAR(100) NOT NULL,

     teaching_mode VARCHAR(20) NOT NULL,
     starts_at TIMESTAMPTZ NOT NULL,
     ends_at TIMESTAMPTZ NOT NULL,
     duration_minutes INTEGER NOT NULL,

     hourly_rate NUMERIC(10, 2) NOT NULL,
     total_price NUMERIC(10, 2) NOT NULL,

     status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
     expires_at TIMESTAMPTZ NOT NULL,

     confirmed_at TIMESTAMPTZ,
     rejected_at TIMESTAMPTZ,
     cancelled_at TIMESTAMPTZ,
     cancelled_by UUID,
     completion_requested_by UUID,
     completed_at TIMESTAMPTZ,

     created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
     updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

     CONSTRAINT fk_lessons_student
         FOREIGN KEY (student_id)
             REFERENCES users(id)
             ON DELETE CASCADE,

     CONSTRAINT fk_lessons_teacher
         FOREIGN KEY (teacher_id)
             REFERENCES users(id)
             ON DELETE CASCADE,

     CONSTRAINT fk_lessons_subject
         FOREIGN KEY (teacher_subject_id)
             REFERENCES teacher_subjects(id)
             ON DELETE SET NULL,

     CONSTRAINT fk_lessons_cancelled_by
         FOREIGN KEY (cancelled_by)
             REFERENCES users(id)
             ON DELETE SET NULL,

     CONSTRAINT fk_lessons_completion_requested_by
         FOREIGN KEY (completion_requested_by)
             REFERENCES users(id)
             ON DELETE SET NULL,

     CONSTRAINT chk_lessons_different_users
         CHECK (student_id <> teacher_id),

     CONSTRAINT chk_lessons_subject_name
         CHECK (length(trim(subject_name)) > 0),

     CONSTRAINT chk_lessons_mode
         CHECK (teaching_mode IN ('ONLINE', 'IN_PERSON')),

     CONSTRAINT chk_lessons_status
         CHECK (status IN (
            'PENDING',
            'CONFIRMED',
            'REJECTED',
            'CANCELLED',
            'EXPIRED',
            'COMPLETION_PENDING',
            'COMPLETED',
            'DISPUTED'
        )),

     CONSTRAINT chk_lessons_duration
         CHECK (
             duration_minutes BETWEEN 60 AND 240
                 AND duration_minutes % 30 = 0
),

    CONSTRAINT chk_lessons_dates
        CHECK (
            ends_at > starts_at
            AND ends_at - starts_at =
                duration_minutes * INTERVAL '1 minute'
        ),

    CONSTRAINT chk_lessons_hourly_rate
        CHECK (hourly_rate > 0),

    CONSTRAINT chk_lessons_total_price
        CHECK (total_price > 0)
);

ALTER TABLE lessons
    ADD CONSTRAINT excl_lessons_teacher_schedule
    EXCLUDE USING gist (
    teacher_id WITH =,
    tstzrange(starts_at, ends_at, '[)') WITH &&
)
WHERE (
    status IN (
        'CONFIRMED',
        'COMPLETION_PENDING',
        'COMPLETED',
        'DISPUTED'
    )
);

ALTER TABLE lessons
    ADD CONSTRAINT excl_lessons_student_schedule
    EXCLUDE USING gist (
    student_id WITH =,
    tstzrange(starts_at, ends_at, '[)') WITH &&
)
WHERE (
    status IN (
        'CONFIRMED',
        'COMPLETION_PENDING',
        'COMPLETED',
        'DISPUTED'
    )
);

CREATE INDEX idx_lessons_student_status_start
    ON lessons(student_id, status, starts_at);

CREATE INDEX idx_lessons_teacher_status_start
    ON lessons(teacher_id, status, starts_at);

CREATE INDEX idx_lessons_pending_expiration
    ON lessons(expires_at)
    WHERE status = 'PENDING';
