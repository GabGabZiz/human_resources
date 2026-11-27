package bo.ucb.rrhh.reclutamiento.candidate.application;

public class CandidateDeletionConflictException extends RuntimeException {

    public CandidateDeletionConflictException(Long id) {
        super("No se puede eliminar el candidato con id " + id
                + " porque tiene postulaciones asociadas");
    }
}
