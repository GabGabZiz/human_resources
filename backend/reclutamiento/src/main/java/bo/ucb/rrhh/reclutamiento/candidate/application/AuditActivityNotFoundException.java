package bo.ucb.rrhh.reclutamiento.candidate.application;

public class AuditActivityNotFoundException extends RuntimeException {

    public AuditActivityNotFoundException(Long id) {
        super("No se encontró la actividad de auditoría o consultoría con id " + id);
    }
}
