package bo.ucb.rrhh.reclutamiento.candidate.application;

public class CandidateDocumentNotFoundException extends RuntimeException {
    public CandidateDocumentNotFoundException(Long id) {
        super("No existe el documento de respaldo con identificador " + id);
    }
}
