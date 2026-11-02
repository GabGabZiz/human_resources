package bo.ucb.rrhh.reclutamiento.candidate.application;

public class DuplicateCandidateException extends RuntimeException {

    public DuplicateCandidateException(String documentType, String documentNumber) {
        super("Ya existe un candidato con el documento " + documentType + " " + documentNumber);
    }
}
