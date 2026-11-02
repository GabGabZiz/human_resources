INSERT INTO user_type (name, description, tx_user, tx_host, status)
SELECT 'ADMIN', 'Administración completa del sistema', 'flyway', 'migration', TRUE
WHERE NOT EXISTS (SELECT 1 FROM user_type WHERE UPPER(name) = 'ADMIN');

INSERT INTO user_type (name, description, tx_user, tx_host, status)
SELECT 'RECRUITER', 'Gestión de candidatos y procesos de reclutamiento', 'flyway', 'migration', TRUE
WHERE NOT EXISTS (SELECT 1 FROM user_type WHERE UPPER(name) = 'RECRUITER');

INSERT INTO user_type (name, description, tx_user, tx_host, status)
SELECT 'VIEWER', 'Consulta de información sin permisos de modificación', 'flyway', 'migration', TRUE
WHERE NOT EXISTS (SELECT 1 FROM user_type WHERE UPPER(name) = 'VIEWER');
