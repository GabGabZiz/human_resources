package bo.ucb.rrhh.reclutamiento.security.application;

public class LoginRejectedException extends RuntimeException {
    private final String field;

    public LoginRejectedException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
