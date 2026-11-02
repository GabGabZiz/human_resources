package bo.ucb.rrhh.reclutamiento.candidate.application;

public class DuplicateCatalogEntryException extends RuntimeException {

    public DuplicateCatalogEntryException(String catalogName, String title) {
        super("Ya existe " + catalogName + " con el título " + title);
    }
}
