ALTER TABLE resume
    ADD COLUMN extraction_status VARCHAR(30) NOT NULL DEFAULT 'not_processed',
    ADD COLUMN extracted_records INTEGER NOT NULL DEFAULT 0,
    ADD COLUMN extraction_warnings TEXT;

ALTER TABLE resume
    ADD CONSTRAINT ck_resume_extraction_status
        CHECK (extraction_status IN ('not_processed', 'processed', 'partial')),
    ADD CONSTRAINT ck_resume_extracted_records
        CHECK (extracted_records >= 0);
