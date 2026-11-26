ALTER TABLE ranking_configuration
    ADD COLUMN strength_threshold NUMERIC(5, 2) NOT NULL DEFAULT 80.00,
    ADD COLUMN weakness_threshold NUMERIC(5, 2) NOT NULL DEFAULT 60.00,
    ADD COLUMN minimum_compliance_percentage NUMERIC(5, 2) NOT NULL DEFAULT 70.00;

ALTER TABLE ranking_configuration
    ADD CONSTRAINT ck_ranking_configuration_strength_threshold
        CHECK (strength_threshold >= 0 AND strength_threshold <= 100),
    ADD CONSTRAINT ck_ranking_configuration_weakness_threshold
        CHECK (weakness_threshold >= 0 AND weakness_threshold <= 100),
    ADD CONSTRAINT ck_ranking_configuration_minimum_compliance
        CHECK (minimum_compliance_percentage >= 0 AND minimum_compliance_percentage <= 100),
    ADD CONSTRAINT ck_ranking_configuration_threshold_order
        CHECK (weakness_threshold < strength_threshold);
