package bo.ucb.rrhh.reclutamiento.candidate.application;

public class InvalidCandidateDocumentException extends RuntimeException {
    public InvalidCandidateDocumentException(String message) {
        super(message);
    }
}
