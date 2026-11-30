CREATE TABLE lesson_reschedule_requests (

    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    lesson_id UUID NOT NULL,

    requested_by UUID NOT NULL,

    proposed_starts_at TIMESTAMPTZ NOT NULL,
    proposed_ends_at TIMESTAMPTZ NOT NULL,
    proposed_duration_minutes INTEGER NOT NULL,

    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    expires_at TIMESTAMPTZ NOT NULL,

    responded_by UUID,
    responded_at TIMESTAMPTZ,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_lesson_reschedule_lesson
        FOREIGN KEY (lesson_id)
            REFERENCES lessons(id)
            ON DELETE CASCADE,

    CONSTRAINT fk_lesson_reschedule_requested_by
        FOREIGN KEY (requested_by)
            REFERENCES users(id)
            ON DELETE CASCADE,

    CONSTRAINT fk_lesson_reschedule_responded_by
        FOREIGN KEY (responded_by)
            REFERENCES users(id)
            ON DELETE SET NULL,

    CONSTRAINT chk_lesson_reschedule_status
        CHECK (status IN (
            'PENDING',
            'ACCEPTED',
            'REJECTED',
            'CANCELLED',
            'EXPIRED'
        )),

    CONSTRAINT chk_lesson_reschedule_duration
        CHECK (
            proposed_duration_minutes BETWEEN 60 AND 240
                AND proposed_duration_minutes % 30 = 0
),

    CONSTRAINT chk_lesson_reschedule_dates
        CHECK (
            proposed_ends_at > proposed_starts_at
            AND proposed_ends_at - proposed_starts_at =
                proposed_duration_minutes * INTERVAL '1 minute'
        ),

    CONSTRAINT chk_lesson_reschedule_expiration
        CHECK (expires_at > created_at),

    CONSTRAINT chk_lesson_reschedule_different_users
        CHECK (
            responded_by IS NULL
            OR requested_by <> responded_by
        )
);

CREATE UNIQUE INDEX idx_lesson_reschedule_one_pending
    ON lesson_reschedule_requests (lesson_id)
    WHERE status = 'PENDING';

CREATE INDEX idx_lesson_reschedule_history
    ON lesson_reschedule_requests (lesson_id, created_at DESC);

CREATE INDEX idx_lesson_reschedule_expiration
    ON lesson_reschedule_requests (expires_at)
    WHERE status = 'PENDING';
