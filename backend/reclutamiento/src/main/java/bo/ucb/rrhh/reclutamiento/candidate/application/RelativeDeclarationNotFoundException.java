package bo.ucb.rrhh.reclutamiento.candidate.application;

public class RelativeDeclarationNotFoundException extends RuntimeException {

    public RelativeDeclarationNotFoundException(Long id) {
        super("No se encontró la declaración de familiar con id " + id);
    }
}
