package bo.ucb.rrhh.reclutamiento.candidate.application;

public class AffiliationNotFoundException extends RuntimeException {

    public AffiliationNotFoundException(Long id) {
        super("No se encontró la afiliación con id " + id);
    }
}
