package bo.ucb.rrhh.reclutamiento.security.application;

public class SecurityResourceNotFoundException extends RuntimeException {
    public SecurityResourceNotFoundException(String message) {
        super(message);
    }
}
