package bo.ucb.rrhh.reclutamiento.candidate.application;

public class ResumeDeletionConflictException extends RuntimeException {

    public ResumeDeletionConflictException(Long id) {
        super("No se puede eliminar el currículum con id " + id
                + " porque tiene postulaciones asociadas");
    }
}
