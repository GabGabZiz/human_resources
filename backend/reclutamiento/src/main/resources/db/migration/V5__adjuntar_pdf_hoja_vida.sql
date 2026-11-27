ALTER TABLE resume
    ADD COLUMN file_name VARCHAR(255),
    ADD COLUMN storage_key VARCHAR(100),
    ADD COLUMN content_type VARCHAR(100),
    ADD COLUMN file_size BIGINT,
    ADD COLUMN content_hash VARCHAR(64);

ALTER TABLE resume
    ADD CONSTRAINT uq_resume_storage_key UNIQUE (storage_key),
    ADD CONSTRAINT ck_resume_file_size_positive
        CHECK (file_size IS NULL OR file_size > 0),
    ADD CONSTRAINT ck_resume_file_metadata_complete
        CHECK (
            (storage_key IS NULL AND file_name IS NULL AND content_type IS NULL
                AND file_size IS NULL AND content_hash IS NULL)
            OR
            (storage_key IS NOT NULL AND file_name IS NOT NULL AND content_type IS NOT NULL
                AND file_size IS NOT NULL AND content_hash IS NOT NULL)
        );

CREATE INDEX idx_resume_content_hash ON resume (content_hash);
