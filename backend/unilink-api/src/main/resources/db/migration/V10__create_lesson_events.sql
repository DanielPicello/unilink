CREATE TABLE lesson_events (

    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    lesson_id UUID NOT NULL,

    actor_id UUID,

    event_type VARCHAR(40) NOT NULL,

    previous_status VARCHAR(30),
    new_status VARCHAR(30),

    event_data JSONB NOT NULL DEFAULT '{}'::jsonb,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_lesson_events_lesson
       FOREIGN KEY (lesson_id)
           REFERENCES lessons(id)
           ON DELETE CASCADE,

    CONSTRAINT fk_lesson_events_actor
       FOREIGN KEY (actor_id)
           REFERENCES users(id)
           ON DELETE SET NULL,

    CONSTRAINT chk_lesson_events_type
       CHECK (event_type IN (
            'LESSON_REQUESTED',
            'LESSON_CONFIRMED',
            'LESSON_REJECTED',
            'LESSON_CANCELLED',
            'LESSON_EXPIRED',
            'RESCHEDULE_REQUESTED',
            'RESCHEDULE_ACCEPTED',
            'RESCHEDULE_REJECTED',
            'RESCHEDULE_CANCELLED',
            'RESCHEDULE_EXPIRED',
            'COMPLETION_REQUESTED',
            'LESSON_COMPLETED',
            'LESSON_DISPUTED'
       )),

    CONSTRAINT chk_lesson_events_previous_status
       CHECK (
           previous_status IS NULL
               OR previous_status IN (
                  'PENDING',
                  'CONFIRMED',
                  'REJECTED',
                  'CANCELLED',
                  'EXPIRED',
                  'COMPLETION_PENDING',
                  'COMPLETED',
                  'DISPUTED'
               )
           ),

    CONSTRAINT chk_lesson_events_new_status
       CHECK (
           new_status IS NULL
               OR new_status IN (
                 'PENDING',
                 'CONFIRMED',
                 'REJECTED',
                 'CANCELLED',
                 'EXPIRED',
                 'COMPLETION_PENDING',
                 'COMPLETED',
                 'DISPUTED'
               )
           ),

    CONSTRAINT chk_lesson_events_data
       CHECK (jsonb_typeof(event_data) = 'object')
);

CREATE INDEX idx_lesson_events_history
    ON lesson_events(lesson_id, created_at DESC, id DESC);
