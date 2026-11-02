package bo.ucb.rrhh.reclutamiento.candidate.application;

public class CatalogEntryInUseException extends RuntimeException {

    public CatalogEntryInUseException(String catalogName, Long id) {
        super("No se puede eliminar " + catalogName + " con id " + id + " porque está en uso");
    }
}
