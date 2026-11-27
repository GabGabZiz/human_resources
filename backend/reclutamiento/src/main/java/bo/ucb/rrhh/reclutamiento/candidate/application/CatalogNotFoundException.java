package bo.ucb.rrhh.reclutamiento.candidate.application;

public class CatalogNotFoundException extends RuntimeException {

    public CatalogNotFoundException(String catalogName, Long id) {
        super("No se encontró " + catalogName + " con id " + id);
    }
}
