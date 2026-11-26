WITH normalized AS (
    SELECT id_academic_grade,
           translate(lower(coalesce(title, '') || ' ' || coalesce(grade, '')),
                     'áéíóúüñ', 'aeiouun') AS value
    FROM academic_grade
)
UPDATE academic_grade grade
SET education_type = CASE
        WHEN n.value ~ '(^| )(diplomado|diploma)( |$)' THEN 'DIPLOMA'
        WHEN n.value ~ '(^| )(especialidad|especializacion)( |$)' THEN 'SPECIALIZATION'
        WHEN n.value ~ '(^| )(certificacion|certificado)( |$)' THEN 'CERTIFICATION'
        WHEN n.value ~ '(^| )seminario( |$)' THEN 'SEMINAR'
        WHEN n.value ~ '(^| )(curso|taller)( |$)' THEN 'COURSE'
        WHEN n.value ~ '(doctorado|phd|ph\.d|maestria|master|mba|msc|m\.sc|licenciatura|licenciad|ingenieri|arquitectura|tecnico superior|tecnico medio|bachiller)'
            THEN 'FORMAL_DEGREE'
        ELSE 'OTHER'
    END,
    academic_level = CASE
        WHEN n.value ~ '(^| )(diplomado|diploma|especialidad|especializacion|certificacion|certificado|seminario|curso|taller)( |$)' THEN NULL
        WHEN n.value ~ '(doctorado|phd|ph\.d)' THEN 'DOCTORATE'
        WHEN n.value ~ '(maestria|master|mba|msc|m\.sc)' THEN 'MASTER'
        WHEN n.value ~ '(licenciatura|licenciad|ingenieri|arquitectura)' THEN 'BACHELOR'
        WHEN n.value LIKE '%tecnico superior%' THEN 'TECHNICAL_HIGHER'
        WHEN n.value LIKE '%tecnico medio%' THEN 'TECHNICAL_MIDDLE'
        WHEN n.value LIKE '%bachiller%' THEN 'SECONDARY'
        ELSE NULL
    END,
    classification_status = CASE WHEN n.value ~ '(diplom|especial|certific|seminario|(^| )(curso|taller)( |$)|doctorado|phd|maestria|master|mba|msc|licenciatura|licenciad|ingenieri|arquitectura|tecnico|bachiller)'
                                 THEN 'INFERRED' ELSE 'PENDING_REVIEW' END,
    classification_confidence = CASE WHEN n.value ~ '(diplom|especial|certific|seminario|(^| )(curso|taller)( |$)|doctorado|phd|maestria|master|mba|msc|licenciatura|licenciad|ingenieri|arquitectura|tecnico|bachiller)'
                                     THEN 0.900 ELSE 0 END
FROM normalized n
WHERE n.id_academic_grade = grade.id_academic_grade
  AND grade.classification_status <> 'CONFIRMED';
