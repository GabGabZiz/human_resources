package bo.ucb.rrhh.reclutamiento.candidate.application;

public class WorkReferenceNotFoundException extends RuntimeException {

    public WorkReferenceNotFoundException(Long id) {
        super("No se encontró la referencia laboral con id " + id);
    }
}
