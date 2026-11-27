package bo.ucb.rrhh.reclutamiento.candidate.application;

public class UnknownCatalogException extends RuntimeException {

    public UnknownCatalogException(String path) {
        super("El catálogo " + path + " no existe");
    }
}
