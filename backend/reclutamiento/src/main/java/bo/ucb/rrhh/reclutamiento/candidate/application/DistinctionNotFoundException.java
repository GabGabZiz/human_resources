package bo.ucb.rrhh.reclutamiento.candidate.application;

public class DistinctionNotFoundException extends RuntimeException {

    public DistinctionNotFoundException(Long id) {
        super("No se encontró la distinción con id " + id);
    }
}
