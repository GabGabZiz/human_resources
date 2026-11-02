-- Un candidato no puede registrarse más de una vez con el mismo tipo y número
-- de documento. La restricción también protege ante solicitudes concurrentes.

DROP INDEX IF EXISTS idx_candidate_document;

ALTER TABLE candidate
    ADD CONSTRAINT uq_candidate_document
    UNIQUE (document_type, document_number);
