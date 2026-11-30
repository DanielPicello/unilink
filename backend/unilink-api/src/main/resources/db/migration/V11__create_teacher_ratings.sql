CREATE TABLE teacher_ratings
(
    id         UUID PRIMARY KEY       DEFAULT gen_random_uuid(),

    lesson_id  UUID          NOT NULL UNIQUE,

    rating     NUMERIC(2, 1) NOT NULL,

    created_at TIMESTAMPTZ   NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_teacher_ratings_lesson
        FOREIGN KEY (lesson_id)
            REFERENCES lessons (id)
            ON DELETE CASCADE,

    CONSTRAINT chk_teacher_ratings_value
        CHECK (
            rating >= 1.0
                AND rating <= 5.0
                AND MOD(rating * 2, 1) = 0
            )
);
