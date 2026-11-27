ALTER TABLE call_for_application
    ADD COLUMN description TEXT,
    ADD COLUMN requirements TEXT,
    ADD COLUMN deadline DATE,
    ADD COLUMN unit VARCHAR(150);

UPDATE call_for_application
SET description = COALESCE(description, ''),
    requirements = COALESCE(requirements, ''),
    deadline = COALESCE(deadline, publication_date),
    unit = COALESCE(unit, 'SIN ASIGNAR');

ALTER TABLE call_for_application
    ALTER COLUMN description SET NOT NULL,
    ALTER COLUMN requirements SET NOT NULL,
    ALTER COLUMN deadline SET NOT NULL,
    ALTER COLUMN unit SET NOT NULL,
    ADD CONSTRAINT ck_call_dates CHECK (deadline >= publication_date),
    ADD CONSTRAINT ck_call_state CHECK (state IN ('DRAFT', 'OPEN', 'CLOSED'));

ALTER TABLE postulation
    ADD CONSTRAINT ck_postulation_state CHECK (
        state IN (
            'RECEIVED', 'IN_REVIEW', 'OBSERVED', 'PRESELECTED',
            'IN_TRIO', 'APPROVED', 'REJECTED', 'CLOSED'
        )
    );

ALTER TABLE state_transition
    ADD CONSTRAINT ck_transition_state_from CHECK (
        state_from IS NULL OR state_from IN (
            'RECEIVED', 'IN_REVIEW', 'OBSERVED', 'PRESELECTED',
            'IN_TRIO', 'APPROVED', 'REJECTED', 'CLOSED'
        )
    ),
    ADD CONSTRAINT ck_transition_state_to CHECK (
        state_to IN (
            'RECEIVED', 'IN_REVIEW', 'OBSERVED', 'PRESELECTED',
            'IN_TRIO', 'APPROVED', 'REJECTED', 'CLOSED'
        )
    );
