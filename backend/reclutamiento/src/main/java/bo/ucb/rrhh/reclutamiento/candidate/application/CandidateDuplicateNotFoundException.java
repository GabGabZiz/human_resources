package bo.ucb.rrhh.reclutamiento.candidate.application;

public class CandidateDuplicateNotFoundException extends RuntimeException {
    public CandidateDuplicateNotFoundException(Long id) {
        super("No existe el caso de duplicidad con identificador " + id);
    }
}
