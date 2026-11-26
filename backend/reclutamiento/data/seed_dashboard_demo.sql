-- Datos idempotentes para demostrar todas las métricas del dashboard.
-- Los registros se identifican con el prefijo DASH-DEMO y no reemplazan datos ajenos.

BEGIN;

INSERT INTO call_for_application (
    title, description, requirements, unit, publication_date, deadline, state
)
SELECT
    '[DEMO DASHBOARD] Analista de Innovación',
    'Convocatoria con datos distribuidos para comprobar el dashboard.',
    'Formación, experiencia y evaluación técnica.',
    'Recursos Humanos',
    CURRENT_DATE - 180,
    CURRENT_DATE + 30,
    'OPEN'
WHERE NOT EXISTS (
    SELECT 1 FROM call_for_application
    WHERE title = '[DEMO DASHBOARD] Analista de Innovación'
);

UPDATE call_for_application
SET description = 'Convocatoria con datos distribuidos para comprobar el dashboard.',
    requirements = 'Formación, experiencia, evaluación técnica y documentación de respaldo.',
    unit = 'Recursos Humanos',
    publication_date = CURRENT_DATE,
    deadline = CURRENT_DATE + 30,
    state = 'OPEN'
WHERE title = '[DEMO DASHBOARD] Analista de Innovación';

WITH demo(index, names, first_last_name, second_last_name, day_offset, state) AS (
    VALUES
        (1, 'Andrea', 'Mendoza', 'Ríos', 5, 'RECEIVED'),
        (2, 'Bruno', 'Vargas', 'López', 12, 'RECEIVED'),
        (3, 'Carla', 'Flores', 'Paredes', 20, 'IN_REVIEW'),
        (4, 'Diego', 'Rojas', 'Salvatierra', 28, 'OBSERVED'),
        (5, 'Elena', 'Quispe', 'Mamani', 36, 'APPROVED'),
        (6, 'Fernando', 'Guzmán', 'Ortiz', 44, 'APPROVED'),
        (7, 'Gabriela', 'Rivera', 'Núñez', 52, 'APPROVED'),
        (8, 'Hugo', 'Castro', 'Suárez', 60, 'IN_TRIO'),
        (9, 'Isabel', 'Torrez', 'Campos', 68, 'IN_TRIO'),
        (10, 'Javier', 'Pérez', 'Molina', 76, 'IN_TRIO'),
        (11, 'Karen', 'Aguilar', 'Soto', 84, 'PRESELECTED'),
        (12, 'Luis', 'Fernández', 'Cruz', 88, 'REJECTED'),
        (13, 'Mariana', 'Choque', 'Vega', 105, 'IN_REVIEW'),
        (14, 'Nicolás', 'Valdez', 'Ramos', 125, 'PRESELECTED'),
        (15, 'Olivia', 'Herrera', 'Luna', 150, 'IN_TRIO')
)
INSERT INTO candidate (
    first_last_name, second_last_name, names, document_type, document_number,
    document_issued_in, gender, marital_status, birthdate, birth_place,
    nationality, address, zone, cellphone, email, tx_user, tx_host, tx_date
)
SELECT
    demo.first_last_name,
    demo.second_last_name,
    demo.names,
    'CI',
    'DASH-DEMO-' || LPAD(demo.index::text, 3, '0'),
    'LP',
    CASE WHEN demo.index % 2 = 0 THEN 'Masculino' ELSE 'Femenino' END,
    'Soltero/a',
    DATE '1990-01-01' + demo.index * INTERVAL '120 days',
    'La Paz',
    'Boliviana',
    'Zona Central ' || demo.index,
    'Centro',
    '7000' || LPAD(demo.index::text, 4, '0'),
    'dashboard.demo' || demo.index || '@example.test',
    'dashboard_seed',
    'localhost',
    CURRENT_TIMESTAMP - demo.day_offset * INTERVAL '1 day'
FROM demo
ON CONFLICT (document_type, document_number) DO UPDATE SET
    names = EXCLUDED.names,
    first_last_name = EXCLUDED.first_last_name,
    second_last_name = EXCLUDED.second_last_name;

UPDATE candidate
SET availability = CASE substring(document_number from '[0-9]+$')::integer % 4
        WHEN 0 THEN 'IMMEDIATE'
        WHEN 1 THEN 'FIFTEEN_DAYS'
        WHEN 2 THEN 'THIRTY_DAYS'
        ELSE 'NOT_SPECIFIED'
    END,
    available_from = CASE
        WHEN substring(document_number from '[0-9]+$')::integer % 4 = 0 THEN CURRENT_DATE
        WHEN substring(document_number from '[0-9]+$')::integer % 4 = 1 THEN CURRENT_DATE + 15
        WHEN substring(document_number from '[0-9]+$')::integer % 4 = 2 THEN CURRENT_DATE + 30
        ELSE NULL
    END
WHERE document_number LIKE 'DASH-DEMO-%';

INSERT INTO resume (
    id_candidate, resume_version, resume_date, place, comment,
    tx_user, tx_host, tx_date, extraction_status, extracted_records
)
SELECT
    candidate.id_candidate,
    1,
    CURRENT_DATE - 190,
    'La Paz',
    '[DEMO DASHBOARD] Hoja de vida de prueba',
    'dashboard_seed',
    'localhost',
    candidate.tx_date,
    'processed',
    5
FROM candidate
WHERE candidate.document_number LIKE 'DASH-DEMO-%'
ON CONFLICT (id_candidate, resume_version) DO UPDATE SET
    comment = EXCLUDED.comment,
    extraction_status = EXCLUDED.extraction_status,
    extracted_records = EXCLUDED.extracted_records;

WITH demo(index, day_offset, state) AS (
    VALUES
        (1, 5, 'RECEIVED'), (2, 12, 'RECEIVED'),
        (3, 20, 'IN_REVIEW'), (4, 28, 'OBSERVED'),
        (5, 36, 'APPROVED'), (6, 44, 'APPROVED'), (7, 52, 'APPROVED'),
        (8, 60, 'IN_TRIO'), (9, 68, 'IN_TRIO'), (10, 76, 'IN_TRIO'),
        (11, 84, 'PRESELECTED'), (12, 88, 'REJECTED'),
        (13, 105, 'IN_REVIEW'), (14, 125, 'PRESELECTED'), (15, 150, 'IN_TRIO')
), selected AS (
    SELECT
        demo.index,
        demo.day_offset,
        demo.state,
        resume.id_resume,
        call.id_call_for_application
    FROM demo
    JOIN candidate ON candidate.document_number = 'DASH-DEMO-' || LPAD(demo.index::text, 3, '0')
    JOIN resume ON resume.id_candidate = candidate.id_candidate AND resume.resume_version = 1
    CROSS JOIN LATERAL (
        SELECT id_call_for_application
        FROM call_for_application
        WHERE title = '[DEMO DASHBOARD] Analista de Innovación'
        ORDER BY id_call_for_application
        LIMIT 1
    ) call
)
INSERT INTO postulation (
    id_resume, id_call_for_application, reception_date, register_date,
    state, rules_score, observations
)
SELECT
    selected.id_resume,
    selected.id_call_for_application,
    CURRENT_DATE - selected.day_offset,
    CURRENT_TIMESTAMP - selected.day_offset * INTERVAL '1 day',
    selected.state,
    NULL,
    '[DEMO DASHBOARD] Postulación de prueba'
FROM selected
ON CONFLICT (id_resume, id_call_for_application) DO UPDATE SET
    reception_date = EXCLUDED.reception_date,
    register_date = EXCLUDED.register_date,
    state = EXCLUDED.state,
    observations = EXCLUDED.observations;

-- Secciones de hoja de vida con variaciones deliberadas de completitud.
DELETE FROM academic_grade grade
USING resume, candidate
WHERE grade.id_resume = resume.id_resume
  AND resume.id_candidate = candidate.id_candidate
  AND candidate.document_number LIKE 'DASH-DEMO-%';

DELETE FROM language_skill skill
USING resume, candidate
WHERE skill.id_resume = resume.id_resume
  AND resume.id_candidate = candidate.id_candidate
  AND candidate.document_number LIKE 'DASH-DEMO-%';

DELETE FROM professional_experience experience
USING resume, candidate
WHERE experience.id_resume = resume.id_resume
  AND resume.id_candidate = candidate.id_candidate
  AND candidate.document_number LIKE 'DASH-DEMO-%';

DELETE FROM distinction value
USING resume, candidate
WHERE value.id_resume = resume.id_resume
  AND resume.id_candidate = candidate.id_candidate
  AND candidate.document_number LIKE 'DASH-DEMO-%';

DELETE FROM work_reference reference
USING resume, candidate
WHERE reference.id_resume = resume.id_resume
  AND resume.id_candidate = candidate.id_candidate
  AND candidate.document_number LIKE 'DASH-DEMO-%';

INSERT INTO academic_grade (
    id_resume, title, institution, grade, graduation_date,
    academic_level, education_type, classification_status, classification_confidence
)
SELECT
    resume.id_resume,
    CASE WHEN demo.index IN (1,3,5) THEN 'Maestría en Gestión de Innovación'
         ELSE 'Licenciatura en Ingeniería de Sistemas' END,
    'Universidad Católica Boliviana',
    CASE WHEN demo.index IN (1,3,5) THEN 'Maestría' ELSE 'Licenciatura' END,
    CURRENT_DATE - (5 + demo.index) * INTERVAL '1 year',
    CASE WHEN demo.index IN (1,3,5) THEN 'MASTER' ELSE 'BACHELOR' END,
    'FORMAL_DEGREE',
    'CONFIRMED',
    1.000
FROM generate_series(1, 14) demo(index)
JOIN candidate ON candidate.document_number = 'DASH-DEMO-' || LPAD(demo.index::text, 3, '0')
JOIN resume ON resume.id_candidate = candidate.id_candidate AND resume.resume_version = 1;

INSERT INTO academic_grade (
    id_resume, title, institution, grade, graduation_date,
    academic_level, education_type, classification_status, classification_confidence
)
SELECT
    resume.id_resume,
    CASE demo.index % 3
        WHEN 0 THEN 'Seminario de Transformación Digital'
        WHEN 1 THEN 'Diplomado en Educación Superior'
        ELSE 'Certificación en Gestión de Proyectos'
    END,
    'Universidad Católica Boliviana',
    'Formación complementaria',
    CURRENT_DATE - demo.index * INTERVAL '8 months',
    NULL,
    CASE demo.index % 3 WHEN 0 THEN 'SEMINAR' WHEN 1 THEN 'DIPLOMA' ELSE 'CERTIFICATION' END,
    'CONFIRMED',
    1.000
FROM generate_series(1, 8) demo(index)
JOIN candidate ON candidate.document_number = 'DASH-DEMO-' || LPAD(demo.index::text, 3, '0')
JOIN resume ON resume.id_candidate = candidate.id_candidate AND resume.resume_version = 1;

INSERT INTO language_skill (id_resume, language_name, reading_level, writing_level, speaking_level)
SELECT resume.id_resume, 'Inglés',
       CASE WHEN demo.index <= 4 THEN 'AVANZADO' ELSE 'INTERMEDIO' END,
       'INTERMEDIO',
       CASE WHEN demo.index <= 4 THEN 'AVANZADO' ELSE 'INTERMEDIO' END
FROM generate_series(1, 8) demo(index)
JOIN candidate ON candidate.document_number = 'DASH-DEMO-' || LPAD(demo.index::text, 3, '0')
JOIN resume ON resume.id_candidate = candidate.id_candidate AND resume.resume_version = 1;

INSERT INTO professional_experience (
    id_resume, professional_start_date, work_place, position_title, start_date, end_date
)
SELECT
    resume.id_resume,
    CURRENT_DATE - (3 + demo.index % 7) * INTERVAL '1 year',
    'Organización demostrativa ' || demo.index,
    CASE WHEN demo.index <= 4 THEN 'Especialista Senior' ELSE 'Analista de Proyectos' END,
    CURRENT_DATE - (3 + demo.index % 7) * INTERVAL '1 year',
    CASE WHEN demo.index % 3 = 0 THEN CURRENT_DATE - INTERVAL '2 months' ELSE NULL END
FROM generate_series(1, 11) demo(index)
JOIN candidate ON candidate.document_number = 'DASH-DEMO-' || LPAD(demo.index::text, 3, '0')
JOIN resume ON resume.id_candidate = candidate.id_candidate AND resume.resume_version = 1;

INSERT INTO distinction_class (title)
VALUES ('INSTITUCIONAL DEMO')
ON CONFLICT (title) DO NOTHING;

INSERT INTO distinction_type (title)
VALUES ('RECONOCIMIENTO DEMO')
ON CONFLICT (title) DO NOTHING;

INSERT INTO distinction (
    id_resume, id_distinction_class, id_distinction_type, organization, place, distinction_date
)
SELECT resume.id_resume, class.id_distinction_class, type.id_distinction_type,
       'Universidad Católica Boliviana', 'La Paz', CURRENT_DATE - demo.index * INTERVAL '1 year'
FROM generate_series(1, 6) demo(index)
JOIN candidate ON candidate.document_number = 'DASH-DEMO-' || LPAD(demo.index::text, 3, '0')
JOIN resume ON resume.id_candidate = candidate.id_candidate AND resume.resume_version = 1
CROSS JOIN distinction_class class
CROSS JOIN distinction_type type
WHERE class.title = 'INSTITUCIONAL DEMO'
  AND type.title = 'RECONOCIMIENTO DEMO';

INSERT INTO work_reference (
    id_resume, full_name, position_title, institution, employment_relationship, phone, email
)
SELECT resume.id_resume, 'Referencia Demo ' || demo.index, 'Jefatura inmediata',
       'Organización demostrativa ' || demo.index, 'Superior',
       '22000' || LPAD(demo.index::text, 3, '0'), 'referencia' || demo.index || '@example.test'
FROM generate_series(1, 8) demo(index)
JOIN candidate ON candidate.document_number = 'DASH-DEMO-' || LPAD(demo.index::text, 3, '0')
JOIN resume ON resume.id_candidate = candidate.id_candidate AND resume.resume_version = 1;

DELETE FROM state_transition
WHERE motive LIKE '[DEMO DASHBOARD]%'
  AND id_postulation IN (
      SELECT postulation.id_postulation
      FROM postulation
      JOIN resume USING (id_resume)
      JOIN candidate USING (id_candidate)
      WHERE candidate.document_number LIKE 'DASH-DEMO-%'
  );

INSERT INTO state_transition (
    id_postulation, state_from, state_to, motive, transition_date
)
WITH demo_postulation AS (
    SELECT postulation.*, substring(candidate.document_number from '[0-9]+$')::integer AS candidate_index
    FROM postulation
    JOIN resume USING (id_resume)
    JOIN candidate USING (id_candidate)
    WHERE candidate.document_number LIKE 'DASH-DEMO-%'
)
SELECT id_postulation, 'RECEIVED', 'IN_REVIEW',
       '[DEMO DASHBOARD] Recepción validada', register_date + INTERVAL '1 day'
FROM demo_postulation
WHERE state <> 'RECEIVED'
UNION ALL
SELECT id_postulation, 'IN_REVIEW', 'OBSERVED',
       '[DEMO DASHBOARD] Expediente observado', register_date + INTERVAL '2 days'
FROM demo_postulation
WHERE state = 'OBSERVED'
UNION ALL
SELECT id_postulation, 'IN_REVIEW', 'PRESELECTED',
       '[DEMO DASHBOARD] Requisitos mínimos verificados', register_date + INTERVAL '2 days'
FROM demo_postulation
WHERE state IN ('PRESELECTED', 'IN_TRIO', 'APPROVED', 'REJECTED')
UNION ALL
SELECT id_postulation, 'PRESELECTED', 'IN_TRIO',
       '[DEMO DASHBOARD] Incorporación a terna', register_date + INTERVAL '3 days'
FROM demo_postulation
WHERE state IN ('IN_TRIO', 'APPROVED', 'REJECTED')
UNION ALL
SELECT id_postulation, 'IN_TRIO', state,
       '[DEMO DASHBOARD] Decisión registrada', register_date + INTERVAL '4 days'
FROM demo_postulation
WHERE state IN ('APPROVED', 'REJECTED');

DELETE FROM candidate_evaluation evaluation
USING postulation, resume, candidate
WHERE evaluation.id_postulation = postulation.id_postulation
  AND postulation.id_resume = resume.id_resume
  AND resume.id_candidate = candidate.id_candidate
  AND evaluation.comment = '[DEMO DASHBOARD] Evaluación completada'
  AND candidate.document_number LIKE 'DASH-DEMO-%'
  AND substring(candidate.document_number from '[0-9]+$')::integer NOT IN (5,6,7,8,9,10,11,12,14,15);

INSERT INTO candidate_evaluation (
    id_postulation, evaluator, comment, status, total_score, updated_at
)
SELECT
    postulation.id_postulation,
    'Comité demostrativo',
    '[DEMO DASHBOARD] Evaluación completada',
    'COMPLETED',
    58 + substring(candidate.document_number from '[0-9]+$')::numeric * 2,
    postulation.register_date + INTERVAL '7 days'
FROM postulation
JOIN resume USING (id_resume)
JOIN candidate USING (id_candidate)
WHERE substring(candidate.document_number from '[0-9]+$')::integer IN (5,6,7,8,9,10,11,12,14,15)
  AND candidate.document_number LIKE 'DASH-DEMO-%'
ON CONFLICT (id_postulation) DO UPDATE SET
    evaluator = EXCLUDED.evaluator,
    comment = EXCLUDED.comment,
    status = EXCLUDED.status,
    total_score = EXCLUDED.total_score,
    updated_at = EXCLUDED.updated_at;

DELETE FROM evaluation_score
WHERE id_postulation IN (
    SELECT postulation.id_postulation
    FROM postulation
    JOIN resume USING (id_resume)
    JOIN candidate USING (id_candidate)
    WHERE candidate.document_number LIKE 'DASH-DEMO-%'
);

INSERT INTO evaluation_score (id_postulation, criterion_code, score)
SELECT evaluation.id_postulation, criterion.code, evaluation.total_score
FROM candidate_evaluation evaluation
JOIN postulation USING (id_postulation)
JOIN resume USING (id_resume)
JOIN candidate USING (id_candidate)
CROSS JOIN evaluation_criterion criterion
WHERE candidate.document_number LIKE 'DASH-DEMO-%';

UPDATE postulation
SET rules_score = evaluation.total_score
FROM candidate_evaluation evaluation
WHERE evaluation.id_postulation = postulation.id_postulation
  AND postulation.id_postulation IN (
      SELECT p.id_postulation
      FROM postulation p
      JOIN resume r USING (id_resume)
      JOIN candidate c USING (id_candidate)
      WHERE c.document_number LIKE 'DASH-DEMO-%'
  );

INSERT INTO document_type (title)
VALUES ('Documento demostrativo de respaldo')
ON CONFLICT (title) DO NOTHING;

DELETE FROM attached_document
WHERE content_hash LIKE 'dashboard-demo-DASH-DEMO-%';

INSERT INTO attached_document (
    id_postulation, id_document_type, name, url, content_hash, document_date
)
SELECT
    postulation.id_postulation,
    document_type.id_document_type,
    'respaldo-dashboard-' || candidate.document_number || '.pdf',
    '/demo/dashboard/' || candidate.document_number || '.pdf',
    'dashboard-demo-' || candidate.document_number,
    postulation.register_date + INTERVAL '2 days'
FROM postulation
JOIN resume USING (id_resume)
JOIN candidate USING (id_candidate)
CROSS JOIN document_type
WHERE document_type.title = 'Documento demostrativo de respaldo'
  AND candidate.document_number LIKE 'DASH-DEMO-%'
  AND substring(candidate.document_number from '[0-9]+$')::integer NOT IN (4,7,10,13,15)
ON CONFLICT (content_hash) DO UPDATE SET
    document_date = EXCLUDED.document_date;

INSERT INTO tag (name, description, color_hex)
VALUES
    ('Completo', 'Perfil que alcanza el mínimo de completitud.', '#16A34A'),
    ('Observado', 'Postulación que requiere revisión o corrección.', '#D97706'),
    ('Urgente', 'Caso priorizado para seguimiento del analista.', '#DC2626')
ON CONFLICT (name) DO UPDATE SET
    description = EXCLUDED.description,
    color_hex = EXCLUDED.color_hex;

DELETE FROM postulation_tag assignment
USING postulation, resume, candidate, tag
WHERE assignment.id_postulation = postulation.id_postulation
  AND assignment.id_tag = tag.id_tag
  AND postulation.id_resume = resume.id_resume
  AND resume.id_candidate = candidate.id_candidate
  AND candidate.document_number LIKE 'DASH-DEMO-%'
  AND tag.name IN ('Completo', 'Observado', 'Urgente');

INSERT INTO postulation_tag (id_postulation, id_tag, assigned_at)
SELECT postulation.id_postulation, tag.id_tag, CURRENT_TIMESTAMP - INTERVAL '1 day'
FROM postulation
JOIN resume USING (id_resume)
JOIN candidate USING (id_candidate)
CROSS JOIN tag
WHERE candidate.document_number LIKE 'DASH-DEMO-%'
  AND (
      (tag.name = 'Completo' AND substring(candidate.document_number from '[0-9]+$')::integer IN (1,2,3,4,5,6,7,8,9,11))
      OR (tag.name = 'Observado' AND substring(candidate.document_number from '[0-9]+$')::integer = 4)
      OR (tag.name = 'Urgente' AND substring(candidate.document_number from '[0-9]+$')::integer IN (3,13))
  );

INSERT INTO ranking_configuration (
    name, version, description, active, created_by,
    strength_threshold, weakness_threshold, minimum_compliance_percentage
)
VALUES (
    '[DEMO DASHBOARD] Ponderación integral', 1,
    'Configuración demostrativa con perfil, documentos y evaluación.', TRUE, 'dashboard_seed',
    80.00, 60.00, 70.00
)
ON CONFLICT (name, version) DO UPDATE SET
    description = EXCLUDED.description,
    active = EXCLUDED.active,
    strength_threshold = EXCLUDED.strength_threshold,
    weakness_threshold = EXCLUDED.weakness_threshold,
    minimum_compliance_percentage = EXCLUDED.minimum_compliance_percentage;

INSERT INTO ranking_configuration_criterion (
    id_ranking_configuration, area_code, label, weight
)
SELECT configuration.id_ranking_configuration, definition.area_code, definition.label, definition.weight
FROM ranking_configuration configuration
CROSS JOIN (VALUES
    ('PERSONAL_DATA', 'Datos personales', 10.00),
    ('ACADEMIC_FORMATION', 'Formación académica', 15.00),
    ('PROFESSIONAL_EXPERIENCE', 'Experiencia profesional', 20.00),
    ('LANGUAGES', 'Idiomas', 10.00),
    ('COURSES_AND_DISTINCTIONS', 'Cursos y distinciones', 10.00),
    ('REFERENCES', 'Referencias', 10.00),
    ('DOCUMENTS', 'Documentos', 5.00),
    ('EVALUATION_SCORE', 'Puntaje de evaluación', 20.00)
) definition(area_code, label, weight)
WHERE configuration.name = '[DEMO DASHBOARD] Ponderación integral'
  AND configuration.version = 1
ON CONFLICT (id_ranking_configuration, area_code) DO UPDATE SET
    label = EXCLUDED.label,
    weight = EXCLUDED.weight;

INSERT INTO trio (
    id_call_for_application, name, status, created_by, version, generation_date, comments,
    id_ranking_configuration
)
SELECT
    call.id_call_for_application,
    definition.name,
    definition.status,
    'dashboard_seed',
    1,
    CURRENT_TIMESTAMP - definition.day_offset * INTERVAL '1 day',
    definition.comments,
    configuration.id_ranking_configuration
FROM call_for_application call
JOIN ranking_configuration configuration
  ON configuration.name = '[DEMO DASHBOARD] Ponderación integral' AND configuration.version = 1
CROSS JOIN (VALUES
    ('[DEMO DASHBOARD] Terna analítica', 'SUBMITTED', 18,
     'Terna en revisión para visualizar fortalezas, debilidades y cumplimiento.'),
    ('[DEMO DASHBOARD] Terna aprobada', 'APPROVED', 40,
     'Terna con decisión registrada para demostrar el cierre del proceso.')
) definition(name, status, day_offset, comments)
WHERE call.title = '[DEMO DASHBOARD] Analista de Innovación'
  AND NOT EXISTS (SELECT 1 FROM trio WHERE trio.name = definition.name);

UPDATE trio
SET status = definition.status,
    comments = definition.comments,
    id_ranking_configuration = configuration.id_ranking_configuration
FROM (VALUES
    ('[DEMO DASHBOARD] Terna analítica', 'SUBMITTED',
     'Terna en revisión para visualizar fortalezas, debilidades y cumplimiento.'),
    ('[DEMO DASHBOARD] Terna aprobada', 'APPROVED',
     'Terna con decisión registrada para demostrar el cierre del proceso.')
) definition(name, status, comments)
CROSS JOIN ranking_configuration configuration
WHERE trio.name = definition.name
  AND configuration.name = '[DEMO DASHBOARD] Ponderación integral'
  AND configuration.version = 1;

INSERT INTO trio_criterion (id_trio, area_code, label, weight)
SELECT trio.id_trio, definition.area_code, definition.label, definition.weight
FROM trio
CROSS JOIN (VALUES
    ('PERSONAL_DATA', 'Datos personales', 10.00),
    ('ACADEMIC_FORMATION', 'Formación académica', 15.00),
    ('PROFESSIONAL_EXPERIENCE', 'Experiencia profesional', 20.00),
    ('LANGUAGES', 'Idiomas', 10.00),
    ('COURSES_AND_DISTINCTIONS', 'Cursos y distinciones', 10.00),
    ('REFERENCES', 'Referencias', 10.00),
    ('DOCUMENTS', 'Documentos', 5.00),
    ('EVALUATION_SCORE', 'Puntaje de evaluación', 20.00)
) definition(area_code, label, weight)
WHERE trio.name IN ('[DEMO DASHBOARD] Terna analítica', '[DEMO DASHBOARD] Terna aprobada')
ON CONFLICT (id_trio, area_code) DO UPDATE SET
    label = EXCLUDED.label,
    weight = EXCLUDED.weight;

DELETE FROM trio_item item
USING trio
WHERE item.id_trio = trio.id_trio
  AND trio.name IN ('[DEMO DASHBOARD] Terna analítica', '[DEMO DASHBOARD] Terna aprobada');

INSERT INTO trio_item (id_trio, id_postulation, score, comment)
SELECT
    trio.id_trio,
    postulation.id_postulation,
    evaluation.total_score,
    'Perfil incluido para demostrar el dashboard.'
FROM trio
JOIN call_for_application call USING (id_call_for_application)
JOIN postulation ON postulation.id_call_for_application = call.id_call_for_application
JOIN resume USING (id_resume)
JOIN candidate USING (id_candidate)
JOIN candidate_evaluation evaluation USING (id_postulation)
WHERE (
    trio.name = '[DEMO DASHBOARD] Terna analítica'
    AND substring(candidate.document_number from '[0-9]+$')::integer IN (8,9,10)
  ) OR (
    trio.name = '[DEMO DASHBOARD] Terna aprobada'
    AND substring(candidate.document_number from '[0-9]+$')::integer IN (5,6,7)
  )
ON CONFLICT (id_trio, id_postulation) DO UPDATE SET
    score = EXCLUDED.score,
    comment = EXCLUDED.comment;

INSERT INTO trio_item_criterion_result (
    id_trio_item, id_trio_criterion, completion_percentage, weighted_score
)
SELECT
    item.id_trio_item,
    criterion.id_trio_criterion,
    result.completion_percentage,
    result.completion_percentage * criterion.weight / 100
FROM trio_item item
JOIN trio ON trio.id_trio = item.id_trio
JOIN trio_criterion criterion ON criterion.id_trio = trio.id_trio
JOIN candidate_evaluation evaluation ON evaluation.id_postulation = item.id_postulation
JOIN postulation ON postulation.id_postulation = item.id_postulation
JOIN resume ON resume.id_resume = postulation.id_resume
CROSS JOIN LATERAL (
    SELECT CASE criterion.area_code
        WHEN 'PERSONAL_DATA' THEN 100.00
        WHEN 'ACADEMIC_FORMATION' THEN CASE WHEN EXISTS (
            SELECT 1 FROM academic_grade value WHERE value.id_resume = resume.id_resume
        ) THEN 100.00 ELSE 0.00 END
        WHEN 'PROFESSIONAL_EXPERIENCE' THEN CASE WHEN EXISTS (
            SELECT 1 FROM professional_experience value WHERE value.id_resume = resume.id_resume
        ) THEN 100.00 ELSE 0.00 END
        WHEN 'LANGUAGES' THEN CASE WHEN EXISTS (
            SELECT 1 FROM language_skill value WHERE value.id_resume = resume.id_resume
        ) THEN 100.00 ELSE 0.00 END
        WHEN 'COURSES_AND_DISTINCTIONS' THEN CASE WHEN EXISTS (
            SELECT 1 FROM distinction value WHERE value.id_resume = resume.id_resume
        ) THEN 100.00 ELSE 0.00 END
        WHEN 'REFERENCES' THEN CASE WHEN EXISTS (
            SELECT 1 FROM work_reference value WHERE value.id_resume = resume.id_resume
        ) THEN 100.00 ELSE 0.00 END
        WHEN 'DOCUMENTS' THEN CASE WHEN EXISTS (
            SELECT 1 FROM attached_document value WHERE value.id_postulation = item.id_postulation
        ) THEN 100.00 ELSE 0.00 END
        WHEN 'EVALUATION_SCORE' THEN evaluation.total_score
        ELSE 0.00
    END AS completion_percentage
) result
WHERE trio.name IN ('[DEMO DASHBOARD] Terna analítica', '[DEMO DASHBOARD] Terna aprobada')
ON CONFLICT (id_trio_item, id_trio_criterion) DO UPDATE SET
    completion_percentage = EXCLUDED.completion_percentage,
    weighted_score = EXCLUDED.weighted_score;

UPDATE trio_item item
SET score = totals.total_score
FROM (
    SELECT result.id_trio_item, SUM(result.weighted_score)::numeric(7,2) AS total_score
    FROM trio_item_criterion_result result
    GROUP BY result.id_trio_item
) totals, trio
WHERE totals.id_trio_item = item.id_trio_item
  AND trio.id_trio = item.id_trio
  AND trio.name IN ('[DEMO DASHBOARD] Terna analítica', '[DEMO DASHBOARD] Terna aprobada');

DELETE FROM trio_observation observation
USING trio
WHERE observation.id_trio = trio.id_trio
  AND trio.name IN ('[DEMO DASHBOARD] Terna analítica', '[DEMO DASHBOARD] Terna aprobada')
  AND observation.author = 'Comité demostrativo';

INSERT INTO trio_observation (id_trio, author, text, created_at)
SELECT trio.id_trio, 'Comité demostrativo',
       CASE WHEN trio.status = 'APPROVED'
            THEN 'La terna fue aprobada por su balance entre experiencia, formación y evaluación.'
            ELSE 'Revisar la documentación faltante y comparar las áreas débiles antes de decidir.' END,
       trio.generation_date + INTERVAL '2 days'
FROM trio
WHERE trio.name IN ('[DEMO DASHBOARD] Terna analítica', '[DEMO DASHBOARD] Terna aprobada');

COMMIT;
