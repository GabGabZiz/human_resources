package bo.ucb.rrhh.reclutamiento.security.application;

public class SecurityConflictException extends RuntimeException {
    public SecurityConflictException(String message) {
        super(message);
    }
}
