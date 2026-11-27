BEGIN;

-- Escenario reutilizable para probar la selección de ternas por requisitos.
INSERT INTO call_for_application (
    title, call_code, subject_code, subject_name, description, requirements, unit,
    id_academic_department, id_academic_subject, publication_date, deadline,
    min_professional_experience_months, min_teaching_experience_months,
    higher_education_diploma_required, cv_format_version, subject_plan_format_version, state
)
VALUES (
    '[PRUEBA TERNAS] Docente de Gestión del Talento Humano',
    'DEMO-TERNA-REQ-2026', 'ADM-230', 'Gestión del Talento Humano',
    'Convocatoria demostrativa para validar el cálculo de cumplimiento de requisitos y la selección automática de ternas.',
    'Formación afín, experiencia profesional y docente, diplomado en Educación Superior y respaldos documentales.',
    'Departamento de Administración de Empresas', 3, 6,
    DATE '2026-11-26', DATE '2026-12-31', 36, 12, true, 'V.24', 'V.24', 'OPEN'
)
ON CONFLICT (call_code) DO UPDATE SET
    title = EXCLUDED.title,
    subject_code = EXCLUDED.subject_code,
    subject_name = EXCLUDED.subject_name,
    description = EXCLUDED.description,
    requirements = EXCLUDED.requirements,
    unit = EXCLUDED.unit,
    id_academic_department = EXCLUDED.id_academic_department,
    id_academic_subject = EXCLUDED.id_academic_subject,
    publication_date = EXCLUDED.publication_date,
    deadline = EXCLUDED.deadline,
    min_professional_experience_months = EXCLUDED.min_professional_experience_months,
    min_teaching_experience_months = EXCLUDED.min_teaching_experience_months,
    higher_education_diploma_required = EXCLUDED.higher_education_diploma_required,
    cv_format_version = EXCLUDED.cv_format_version,
    subject_plan_format_version = EXCLUDED.subject_plan_format_version,
    state = 'OPEN';

DELETE FROM call_academic_requirement
WHERE id_call_for_application = (SELECT id_call_for_application FROM call_for_application WHERE call_code = 'DEMO-TERNA-REQ-2026');

INSERT INTO call_academic_requirement
    (id_call_for_application, requirement_type, description, required, sort_order)
VALUES
    ((SELECT id_call_for_application FROM call_for_application WHERE call_code = 'DEMO-TERNA-REQ-2026'), 'UNDERGRADUATE', 'Administración de Empresas', true, 1),
    ((SELECT id_call_for_application FROM call_for_application WHERE call_code = 'DEMO-TERNA-REQ-2026'), 'UNDERGRADUATE', 'Psicología', true, 2),
    ((SELECT id_call_for_application FROM call_for_application WHERE call_code = 'DEMO-TERNA-REQ-2026'), 'POSTGRADUATE', 'Maestría en Gestión del Talento Humano', false, 3);

DELETE FROM call_document_requirement
WHERE id_call_for_application = (SELECT id_call_for_application FROM call_for_application WHERE call_code = 'DEMO-TERNA-REQ-2026');

INSERT INTO call_document_requirement
    (id_call_for_application, code, label, required, format_version, sort_order)
VALUES
    ((SELECT id_call_for_application FROM call_for_application WHERE call_code = 'DEMO-TERNA-REQ-2026'), 'UCB_RESUME', 'Hoja de vida institucional UCB', true, 'V.24', 1),
    ((SELECT id_call_for_application FROM call_for_application WHERE call_code = 'DEMO-TERNA-REQ-2026'), 'IDENTITY_COPY', 'Copia de identificación', true, NULL, 2),
    ((SELECT id_call_for_application FROM call_for_application WHERE call_code = 'DEMO-TERNA-REQ-2026'), 'ACADEMIC_SUPPORT', 'Respaldos de formación académica', true, NULL, 3),
    ((SELECT id_call_for_application FROM call_for_application WHERE call_code = 'DEMO-TERNA-REQ-2026'), 'PROFESSIONAL_SUPPORT', 'Respaldos de experiencia profesional', false, NULL, 4),
    ((SELECT id_call_for_application FROM call_for_application WHERE call_code = 'DEMO-TERNA-REQ-2026'), 'TEACHING_SUPPORT', 'Respaldos de experiencia docente', false, NULL, 5);

INSERT INTO candidate (
    names, first_last_name, second_last_name, document_type, document_number,
    document_issued_in, gender, marital_status, birthdate, birth_place, nationality,
    address, zone, pension_fund, cellphone, email, tx_user, tx_host, active,
    availability, available_from
)
VALUES
    ('Valeria Fernanda', 'Mendoza', 'Rojas', 'CI', 'TEST-TERNA-001', 'LA PAZ', 'FEMENINO', 'SOLTERA', DATE '1988-04-12', 'LA PAZ', 'BOLIVIANA', 'AV. ARCE 1200', 'SOPOCACHI', 'FUTURO', '70010001', 'valeria.demo@ucb.test', 'seed-ternas', 'localhost', true, 'IMMEDIATE', DATE '2026-11-26'),
    ('Diego Alejandro', 'Quiroga', 'Vargas', 'CI', 'TEST-TERNA-002', 'COCHABAMBA', 'MASCULINO', 'CASADO', DATE '1990-08-21', 'COCHABAMBA', 'BOLIVIANA', 'AV. AMÉRICA 450', 'QUERU QUERU', 'PREVISIÓN', '70010002', 'diego.demo@ucb.test', 'seed-ternas', 'localhost', true, 'FIFTEEN_DAYS', DATE '2026-12-10'),
    ('Camila Andrea', 'Flores', 'Mamani', 'CI', 'TEST-TERNA-003', 'LA PAZ', 'FEMENINO', 'SOLTERA', DATE '1993-02-14', 'EL ALTO', 'BOLIVIANA', 'CALLE 12 NRO. 88', NULL, NULL, '70010003', 'camila.demo@ucb.test', 'seed-ternas', 'localhost', true, 'THIRTY_DAYS', DATE '2026-12-26'),
    ('Martín Eduardo', 'Salazar', 'Pinto', 'CI', 'TEST-TERNA-004', 'SANTA CRUZ', 'MASCULINO', NULL, DATE '1985-11-05', 'SANTA CRUZ', 'BOLIVIANA', NULL, NULL, NULL, '70010004', NULL, 'seed-ternas', 'localhost', true, 'NOT_SPECIFIED', NULL),
    ('Lucía Belén', 'Torres', 'Choque', 'CI', 'TEST-TERNA-005', NULL, NULL, NULL, DATE '1996-06-30', NULL, 'BOLIVIANA', NULL, NULL, NULL, NULL, NULL, 'seed-ternas', 'localhost', true, 'NOT_SPECIFIED', NULL)
ON CONFLICT (document_type, document_number) DO UPDATE SET
    names = EXCLUDED.names,
    first_last_name = EXCLUDED.first_last_name,
    second_last_name = EXCLUDED.second_last_name,
    email = EXCLUDED.email,
    cellphone = EXCLUDED.cellphone,
    availability = EXCLUDED.availability,
    available_from = EXCLUDED.available_from,
    active = true;

INSERT INTO resume (
    id_candidate, resume_version, resume_date, place, comment, tx_user, tx_host,
    file_name, storage_key, content_type, file_size, content_hash,
    extraction_status, extracted_records
)
SELECT c.id_candidate, 1, DATE '2026-11-26', 'LA PAZ',
       'Hoja de vida para escenario demostrativo de ternas', 'seed-ternas', 'localhost',
       CASE WHEN c.document_number IN ('TEST-TERNA-001','TEST-TERNA-002','TEST-TERNA-003') THEN lower(c.document_number) || '.pdf' END,
       CASE WHEN c.document_number IN ('TEST-TERNA-001','TEST-TERNA-002','TEST-TERNA-003') THEN 'demo/ternas/' || lower(c.document_number) || '.pdf' END,
       CASE WHEN c.document_number IN ('TEST-TERNA-001','TEST-TERNA-002','TEST-TERNA-003') THEN 'application/pdf' END,
       CASE WHEN c.document_number IN ('TEST-TERNA-001','TEST-TERNA-002','TEST-TERNA-003') THEN 250000 END,
       CASE WHEN c.document_number IN ('TEST-TERNA-001','TEST-TERNA-002','TEST-TERNA-003') THEN md5(c.document_number || '-resume') END,
       'processed', 8
FROM candidate c
WHERE c.document_number IN (
    'TEST-TERNA-001','TEST-TERNA-002','TEST-TERNA-003','TEST-TERNA-004','TEST-TERNA-005'
)
ON CONFLICT (id_candidate, resume_version) DO UPDATE SET
    resume_date = EXCLUDED.resume_date,
    comment = EXCLUDED.comment,
    file_name = EXCLUDED.file_name,
    storage_key = EXCLUDED.storage_key,
    content_type = EXCLUDED.content_type,
    file_size = EXCLUDED.file_size,
    content_hash = EXCLUDED.content_hash,
    extraction_status = 'processed';

-- Formación académica.
INSERT INTO academic_grade
    (id_resume, title, institution, grade, graduation_date, academic_level, education_type, classification_status, classification_confidence)
SELECT r.id_resume, v.title, v.institution, v.grade, v.graduation_date, v.academic_level, v.education_type, 'CONFIRMED', 1
FROM (VALUES
    ('TEST-TERNA-001','Licenciatura en Administración de Empresas','Universidad Católica Boliviana','Licenciatura',DATE '2011-12-01','BACHELOR','FORMAL_DEGREE'),
    ('TEST-TERNA-001','Maestría en Gestión del Talento Humano','Universidad Mayor de San Andrés','Maestría',DATE '2016-09-01','MASTER','FORMAL_DEGREE'),
    ('TEST-TERNA-001','Diplomado en Educación Superior','Universidad Católica Boliviana','Diplomado',DATE '2018-06-01',NULL,'DIPLOMA'),
    ('TEST-TERNA-002','Licenciatura en Psicología','Universidad Católica Boliviana','Licenciatura',DATE '2013-11-01','BACHELOR','FORMAL_DEGREE'),
    ('TEST-TERNA-002','Diplomado en Educación Superior','Universidad Católica Boliviana','Diplomado',DATE '2020-04-01',NULL,'DIPLOMA'),
    ('TEST-TERNA-003','Licenciatura en Administración de Empresas','Universidad Privada Boliviana','Licenciatura',DATE '2017-12-01','BACHELOR','FORMAL_DEGREE'),
    ('TEST-TERNA-003','Diplomado en Educación Superior','Universidad Católica Boliviana','Diplomado',DATE '2023-07-01',NULL,'DIPLOMA'),
    ('TEST-TERNA-004','Licenciatura en Ingeniería de Sistemas','Universidad Autónoma Gabriel René Moreno','Licenciatura',DATE '2009-12-01','BACHELOR','FORMAL_DEGREE')
) AS v(document_number,title,institution,grade,graduation_date,academic_level,education_type)
JOIN candidate c ON c.document_number = v.document_number
JOIN resume r ON r.id_candidate = c.id_candidate AND r.resume_version = 1
WHERE NOT EXISTS (
    SELECT 1 FROM academic_grade ag WHERE ag.id_resume = r.id_resume AND ag.title = v.title
);

-- Experiencia profesional, con duraciones que producen distintos cumplimientos.
INSERT INTO professional_experience
    (id_resume, professional_start_date, work_place, position_title, start_date, end_date)
SELECT r.id_resume, v.start_date, v.work_place, v.position_title, v.start_date, v.end_date
FROM (VALUES
    ('TEST-TERNA-001','Banco Nacional de Bolivia','Jefa de Gestión Humana',DATE '2019-01-01',NULL),
    ('TEST-TERNA-002','Fundación Educación y Futuro','Responsable de Talento Humano',DATE '2021-01-01',DATE '2025-12-31'),
    ('TEST-TERNA-003','Consultora Personas SRL','Analista de Recursos Humanos',DATE '2024-01-01',DATE '2025-12-31'),
    ('TEST-TERNA-004','Tecnología Andina','Gerente de Operaciones',DATE '2018-01-01',NULL)
) AS v(document_number,work_place,position_title,start_date,end_date)
JOIN candidate c ON c.document_number = v.document_number
JOIN resume r ON r.id_candidate = c.id_candidate AND r.resume_version = 1
WHERE NOT EXISTS (
    SELECT 1 FROM professional_experience pe
    WHERE pe.id_resume = r.id_resume AND pe.work_place = v.work_place AND pe.position_title = v.position_title
);

INSERT INTO teaching_experience
    (id_resume, teaching_start_date, ucb_teaching_start_date, subject, university, start_date, end_date)
SELECT r.id_resume, v.start_date, v.start_date, v.subject, v.university, v.start_date, v.end_date
FROM (VALUES
    ('TEST-TERNA-001','Gestión del Talento Humano','Universidad Católica Boliviana',DATE '2022-02-01',NULL),
    ('TEST-TERNA-002','Psicología Organizacional','Universidad Privada del Valle',DATE '2024-01-01',DATE '2025-06-30')
) AS v(document_number,subject,university,start_date,end_date)
JOIN candidate c ON c.document_number = v.document_number
JOIN resume r ON r.id_candidate = c.id_candidate AND r.resume_version = 1
WHERE NOT EXISTS (
    SELECT 1 FROM teaching_experience te
    WHERE te.id_resume = r.id_resume AND te.subject = v.subject AND te.university = v.university
);

INSERT INTO language_skill (id_resume, language_name, reading_level, writing_level, speaking_level)
SELECT r.id_resume, v.language_name, v.reading_level, v.writing_level, v.speaking_level
FROM (VALUES
    ('TEST-TERNA-001','INGLÉS','AVANZADO','AVANZADO','AVANZADO'),
    ('TEST-TERNA-002','INGLÉS','INTERMEDIO','INTERMEDIO','INTERMEDIO'),
    ('TEST-TERNA-003','INGLÉS','BÁSICO','BÁSICO','BÁSICO')
) AS v(document_number,language_name,reading_level,writing_level,speaking_level)
JOIN candidate c ON c.document_number = v.document_number
JOIN resume r ON r.id_candidate = c.id_candidate AND r.resume_version = 1
WHERE NOT EXISTS (
    SELECT 1 FROM language_skill ls WHERE ls.id_resume = r.id_resume AND ls.language_name = v.language_name
);

INSERT INTO work_reference
    (id_resume, full_name, position_title, institution, employment_relationship, phone, email)
SELECT r.id_resume, v.full_name, v.position_title, v.institution, 'SUPERVISOR DIRECTO', v.phone, v.email
FROM (VALUES
    ('TEST-TERNA-001','María Elena Arce','Gerente Nacional','Banco Nacional de Bolivia','70020001','maria.arce@demo.test'),
    ('TEST-TERNA-002','Carlos Alberto Rocha','Director Ejecutivo','Fundación Educación y Futuro','70020002','carlos.rocha@demo.test')
) AS v(document_number,full_name,position_title,institution,phone,email)
JOIN candidate c ON c.document_number = v.document_number
JOIN resume r ON r.id_candidate = c.id_candidate AND r.resume_version = 1
WHERE NOT EXISTS (
    SELECT 1 FROM work_reference wr WHERE wr.id_resume = r.id_resume AND wr.full_name = v.full_name
);

INSERT INTO publication
    (id_resume, id_publication_type, title, publication_place, publication_date)
SELECT r.id_resume, 94, 'Gestión humana basada en competencias', 'LA PAZ', DATE '2024-05-15'
FROM candidate c
JOIN resume r ON r.id_candidate = c.id_candidate AND r.resume_version = 1
WHERE c.document_number = 'TEST-TERNA-001'
  AND NOT EXISTS (
      SELECT 1 FROM publication p
      WHERE p.id_resume = r.id_resume AND p.title = 'Gestión humana basada en competencias'
  );

-- Respaldos usados por los requisitos documentales.
INSERT INTO candidate_document
    (id_candidate, document_type, file_name, storage_key, content_type, file_size, content_hash)
SELECT c.id_candidate, v.document_type, v.file_name, v.storage_key, 'application/pdf', 100000, md5(v.storage_key)
FROM (VALUES
    ('TEST-TERNA-001','IDENTITY_COPY','identificacion-valeria.pdf','demo/ternas/001-identidad.pdf'),
    ('TEST-TERNA-001','ACADEMIC_SUPPORT','respaldos-academicos-valeria.pdf','demo/ternas/001-academico.pdf'),
    ('TEST-TERNA-001','PROFESSIONAL_SUPPORT','respaldos-profesionales-valeria.pdf','demo/ternas/001-profesional.pdf'),
    ('TEST-TERNA-001','TEACHING_SUPPORT','respaldos-docentes-valeria.pdf','demo/ternas/001-docente.pdf'),
    ('TEST-TERNA-002','IDENTITY_COPY','identificacion-diego.pdf','demo/ternas/002-identidad.pdf'),
    ('TEST-TERNA-002','ACADEMIC_SUPPORT','respaldos-academicos-diego.pdf','demo/ternas/002-academico.pdf'),
    ('TEST-TERNA-003','IDENTITY_COPY','identificacion-camila.pdf','demo/ternas/003-identidad.pdf'),
    ('TEST-TERNA-004','IDENTITY_COPY','identificacion-martin.pdf','demo/ternas/004-identidad.pdf')
) AS v(document_number,document_type,file_name,storage_key)
JOIN candidate c ON c.document_number = v.document_number
ON CONFLICT (storage_key) DO UPDATE SET
    file_name = EXCLUDED.file_name,
    content_type = 'application/pdf';

INSERT INTO postulation
    (id_resume, id_call_for_application, reception_date, state, rules_score, observations)
SELECT r.id_resume, cfa.id_call_for_application, DATE '2026-11-26', 'PRESELECTED', v.rules_score,
       'Postulación demostrativa para pruebas de cumplimiento de requisitos'
FROM (VALUES
    ('TEST-TERNA-001',92.00),
    ('TEST-TERNA-002',84.00),
    ('TEST-TERNA-003',76.00),
    ('TEST-TERNA-004',68.00),
    ('TEST-TERNA-005',60.00)
) AS v(document_number,rules_score)
JOIN candidate c ON c.document_number = v.document_number
JOIN resume r ON r.id_candidate = c.id_candidate AND r.resume_version = 1
CROSS JOIN call_for_application cfa
WHERE cfa.call_code = 'DEMO-TERNA-REQ-2026'
ON CONFLICT (id_resume, id_call_for_application) DO UPDATE SET
    reception_date = EXCLUDED.reception_date,
    rules_score = EXCLUDED.rules_score,
    observations = EXCLUDED.observations;

INSERT INTO candidate_evaluation
    (id_postulation, evaluator, comment, status, total_score, updated_at)
SELECT p.id_postulation, 'Comité de prueba', 'Evaluación completada para habilitar la creación de la terna',
       'COMPLETED', v.total_score, CURRENT_TIMESTAMP
FROM (VALUES
    ('TEST-TERNA-001',92.00),
    ('TEST-TERNA-002',84.00),
    ('TEST-TERNA-003',76.00),
    ('TEST-TERNA-004',68.00),
    ('TEST-TERNA-005',60.00)
) AS v(document_number,total_score)
JOIN candidate c ON c.document_number = v.document_number
JOIN resume r ON r.id_candidate = c.id_candidate AND r.resume_version = 1
JOIN postulation p ON p.id_resume = r.id_resume
JOIN call_for_application cfa ON cfa.id_call_for_application = p.id_call_for_application
WHERE cfa.call_code = 'DEMO-TERNA-REQ-2026'
ON CONFLICT (id_postulation) DO UPDATE SET
    evaluator = EXCLUDED.evaluator,
    comment = EXCLUDED.comment,
    status = 'COMPLETED',
    total_score = EXCLUDED.total_score,
    updated_at = CURRENT_TIMESTAMP;

INSERT INTO evaluation_score (id_postulation, criterion_code, score)
SELECT p.id_postulation, ec.code, v.total_score
FROM (VALUES
    ('TEST-TERNA-001',92.00),
    ('TEST-TERNA-002',84.00),
    ('TEST-TERNA-003',76.00),
    ('TEST-TERNA-004',68.00),
    ('TEST-TERNA-005',60.00)
) AS v(document_number,total_score)
JOIN candidate c ON c.document_number = v.document_number
JOIN resume r ON r.id_candidate = c.id_candidate AND r.resume_version = 1
JOIN postulation p ON p.id_resume = r.id_resume
JOIN call_for_application cfa ON cfa.id_call_for_application = p.id_call_for_application
CROSS JOIN evaluation_criterion ec
WHERE cfa.call_code = 'DEMO-TERNA-REQ-2026'
ON CONFLICT (id_postulation, criterion_code) DO UPDATE SET score = EXCLUDED.score;

-- Los primeros tres tienen al menos un adjunto para diferenciar la completitud general del perfil.
INSERT INTO attached_document
    (id_postulation, id_document_type, name, url, content_hash)
SELECT p.id_postulation, 51, 'Respaldo demostrativo',
       'demo://ternas/' || lower(c.document_number) || '/respaldo.pdf',
       md5(c.document_number || '-attached')
FROM candidate c
JOIN resume r ON r.id_candidate = c.id_candidate AND r.resume_version = 1
JOIN postulation p ON p.id_resume = r.id_resume
JOIN call_for_application cfa ON cfa.id_call_for_application = p.id_call_for_application
WHERE cfa.call_code = 'DEMO-TERNA-REQ-2026'
  AND c.document_number IN ('TEST-TERNA-001','TEST-TERNA-002','TEST-TERNA-003')
ON CONFLICT (content_hash) DO UPDATE SET name = EXCLUDED.name;

COMMIT;

SELECT
    cfa.id_call_for_application AS call_id,
    cfa.call_code,
    cfa.title,
    cfa.state,
    cfa.deadline,
    count(p.id_postulation) AS postulations
FROM call_for_application cfa
LEFT JOIN postulation p ON p.id_call_for_application = cfa.id_call_for_application
WHERE cfa.call_code = 'DEMO-TERNA-REQ-2026'
GROUP BY cfa.id_call_for_application, cfa.call_code, cfa.title, cfa.state, cfa.deadline;

SELECT
    p.id_postulation,
    concat_ws(' ', c.names, c.first_last_name, c.second_last_name) AS candidate,
    p.state,
    ce.status AS evaluation_status,
    ce.total_score AS evaluation_score
FROM postulation p
JOIN resume r ON r.id_resume = p.id_resume
JOIN candidate c ON c.id_candidate = r.id_candidate
JOIN call_for_application cfa ON cfa.id_call_for_application = p.id_call_for_application
LEFT JOIN candidate_evaluation ce ON ce.id_postulation = p.id_postulation
WHERE cfa.call_code = 'DEMO-TERNA-REQ-2026'
ORDER BY c.document_number;
