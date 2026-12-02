CREATE TABLE material_files (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

    uploaded_by_user_id UUID NOT NULL,

    original_filename VARCHAR(255) NOT NULL,
    content_type VARCHAR(150) NOT NULL,
    size_bytes BIGINT NOT NULL,
    content BYTEA NOT NULL,

    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT fk_material_files_uploaded_by
        FOREIGN KEY (uploaded_by_user_id)
            REFERENCES users(id)
            ON DELETE CASCADE,

    CONSTRAINT chk_material_files_filename
        CHECK (LENGTH(BTRIM(original_filename)) > 0),

    CONSTRAINT chk_material_files_size
        CHECK (size_bytes BETWEEN 1 AND 10485760),

    CONSTRAINT chk_material_files_content_length
        CHECK (OCTET_LENGTH(content) = size_bytes),

    CONSTRAINT chk_material_files_content_type
        CHECK (
            content_type IN (
                 'application/pdf',
                 'image/png',
                 'image/jpeg',
                 'application/vnd.openxmlformats-officedocument.wordprocessingml.document',
                 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'
            )
        )
);

CREATE TABLE material_shares (
     id UUID PRIMARY KEY DEFAULT gen_random_uuid(),

     file_id UUID NOT NULL,

     teacher_id UUID NOT NULL,
     student_id UUID NOT NULL,

     teacher_subject_id UUID,
     subject_name VARCHAR(100) NOT NULL,

     sent_by_user_id UUID NOT NULL,

     note VARCHAR(1000),

     reply_to_id UUID,

     created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

     CONSTRAINT fk_material_shares_file
         FOREIGN KEY (file_id)
             REFERENCES material_files(id)
             ON DELETE CASCADE,

     CONSTRAINT fk_material_shares_teacher
         FOREIGN KEY (teacher_id)
             REFERENCES teacher_profiles(user_id)
             ON DELETE CASCADE,

     CONSTRAINT fk_material_shares_student
         FOREIGN KEY (student_id)
             REFERENCES student_profiles(user_id)
             ON DELETE CASCADE,

     CONSTRAINT fk_material_shares_subject
         FOREIGN KEY (teacher_subject_id)
             REFERENCES teacher_subjects(id)
             ON DELETE SET NULL,

     CONSTRAINT fk_material_shares_sender
         FOREIGN KEY (sent_by_user_id)
             REFERENCES users(id)
             ON DELETE CASCADE,

     CONSTRAINT fk_material_shares_reply
         FOREIGN KEY (reply_to_id)
             REFERENCES material_shares(id)
             ON DELETE SET NULL,

     CONSTRAINT chk_material_shares_different_users
         CHECK (teacher_id <> student_id),

     CONSTRAINT chk_material_shares_sender
         CHECK (
             sent_by_user_id = teacher_id
                 OR sent_by_user_id = student_id
             ),

     CONSTRAINT chk_material_shares_subject_name
         CHECK (LENGTH(BTRIM(subject_name)) > 0)
);

CREATE INDEX idx_material_files_uploader
    ON material_files (uploaded_by_user_id, created_at DESC);

CREATE INDEX idx_material_shares_teacher
    ON material_shares (
        teacher_id,
        subject_name,
        student_id,
        created_at DESC
    );

CREATE INDEX idx_material_shares_student
    ON material_shares (
        student_id,
        teacher_id,
        subject_name,
        created_at DESC
    );

CREATE INDEX idx_material_shares_file
    ON material_shares (file_id);

CREATE INDEX idx_material_shares_teacher_subject
    ON material_shares (teacher_subject_id);

CREATE INDEX idx_material_shares_reply
    ON material_shares (reply_to_id)
    WHERE reply_to_id IS NOT NULL;

CREATE FUNCTION cleanup_orphan_material_file()
    RETURNS TRIGGER
    LANGUAGE plpgsql
AS $$
BEGIN
DELETE FROM material_files
WHERE id = OLD.file_id
  AND NOT EXISTS (
    SELECT 1
    FROM material_shares
    WHERE file_id = OLD.file_id
);

RETURN NULL;
END;
$$;

CREATE TRIGGER trg_cleanup_orphan_material_file
    AFTER DELETE ON material_shares
    FOR EACH ROW
    EXECUTE FUNCTION cleanup_orphan_material_file();
