ALTER TABLE candidate
    ADD COLUMN availability VARCHAR(30) NOT NULL DEFAULT 'NOT_SPECIFIED',
    ADD COLUMN available_from DATE;

ALTER TABLE candidate
    ADD CONSTRAINT chk_candidate_availability
        CHECK (availability IN ('IMMEDIATE', 'FIFTEEN_DAYS', 'THIRTY_DAYS', 'NOT_SPECIFIED'));

ALTER TABLE academic_grade
    ADD COLUMN academic_level VARCHAR(30),
    ADD COLUMN education_type VARCHAR(30) NOT NULL DEFAULT 'OTHER',
    ADD COLUMN classification_status VARCHAR(30) NOT NULL DEFAULT 'PENDING_REVIEW',
    ADD COLUMN classification_confidence NUMERIC(4, 3) NOT NULL DEFAULT 0;

ALTER TABLE academic_grade
    ADD CONSTRAINT chk_academic_level
        CHECK (academic_level IS NULL OR academic_level IN
               ('SECONDARY', 'TECHNICAL_MIDDLE', 'TECHNICAL_HIGHER', 'BACHELOR', 'MASTER', 'DOCTORATE')),
    ADD CONSTRAINT chk_education_type
        CHECK (education_type IN
               ('FORMAL_DEGREE', 'DIPLOMA', 'SPECIALIZATION', 'COURSE', 'CERTIFICATION', 'SEMINAR', 'OTHER')),
    ADD CONSTRAINT chk_academic_classification_status
        CHECK (classification_status IN ('INFERRED', 'CONFIRMED', 'PENDING_REVIEW')),
    ADD CONSTRAINT chk_academic_classification_confidence
        CHECK (classification_confidence BETWEEN 0 AND 1);

WITH normalized AS (
    SELECT id_academic_grade,
           translate(lower(coalesce(title, '') || ' ' || coalesce(grade, '')),
                     'áéíóúüñ', 'aeiouun') AS value
    FROM academic_grade
)
UPDATE academic_grade grade
SET education_type = CASE
        WHEN n.value LIKE '%diplomad%' OR n.value LIKE '%diploma%' THEN 'DIPLOMA'
        WHEN n.value LIKE '%especialidad%' OR n.value LIKE '%especializacion%' THEN 'SPECIALIZATION'
        WHEN n.value LIKE '%certificacion%' OR n.value LIKE '%certificado%' THEN 'CERTIFICATION'
        WHEN n.value LIKE '%seminario%' THEN 'SEMINAR'
        WHEN n.value LIKE '%curso%' OR n.value LIKE '%taller%' THEN 'COURSE'
        WHEN n.value ~ '(doctorado|phd|ph\.d|maestria|master|mba|msc|m\.sc|licenciatura|licenciad|ingenieri|arquitectura|tecnico superior|tecnico medio|bachiller)'
            THEN 'FORMAL_DEGREE'
        ELSE 'OTHER'
    END,
    academic_level = CASE
        WHEN n.value LIKE '%diplomad%' OR n.value LIKE '%diploma%'
          OR n.value LIKE '%especialidad%' OR n.value LIKE '%especializacion%'
          OR n.value LIKE '%certificacion%' OR n.value LIKE '%certificado%'
          OR n.value LIKE '%seminario%' OR n.value LIKE '%curso%' OR n.value LIKE '%taller%' THEN NULL
        WHEN n.value ~ '(doctorado|phd|ph\.d)' THEN 'DOCTORATE'
        WHEN n.value ~ '(maestria|master|mba|msc|m\.sc)' THEN 'MASTER'
        WHEN n.value ~ '(licenciatura|licenciad|ingenieri|arquitectura)' THEN 'BACHELOR'
        WHEN n.value LIKE '%tecnico superior%' THEN 'TECHNICAL_HIGHER'
        WHEN n.value LIKE '%tecnico medio%' THEN 'TECHNICAL_MIDDLE'
        WHEN n.value LIKE '%bachiller%' THEN 'SECONDARY'
        ELSE NULL
    END,
    classification_status = CASE WHEN n.value ~ '(diplom|especial|certific|seminario|curso|taller|doctorado|phd|maestria|master|mba|msc|licenciatura|licenciad|ingenieri|arquitectura|tecnico|bachiller)'
                                 THEN 'INFERRED' ELSE 'PENDING_REVIEW' END,
    classification_confidence = CASE WHEN n.value ~ '(diplom|especial|certific|seminario|curso|taller|doctorado|phd|maestria|master|mba|msc|licenciatura|licenciad|ingenieri|arquitectura|tecnico|bachiller)'
                                     THEN 0.900 ELSE 0 END
FROM normalized n
WHERE n.id_academic_grade = grade.id_academic_grade;

CREATE INDEX idx_candidate_availability ON candidate (availability);
CREATE INDEX idx_academic_grade_level ON academic_grade (academic_level);
CREATE INDEX idx_academic_grade_type ON academic_grade (education_type);
