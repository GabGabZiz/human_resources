ALTER TABLE trio_item
    ADD COLUMN profile_completion_percentage NUMERIC(5, 2),
    ADD COLUMN requirement_compliance_percentage NUMERIC(5, 2),
    ADD COLUMN mandatory_requirements_met BOOLEAN;
