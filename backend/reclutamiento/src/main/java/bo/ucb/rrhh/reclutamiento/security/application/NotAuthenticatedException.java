package bo.ucb.rrhh.reclutamiento.security.application;

public class NotAuthenticatedException extends RuntimeException {
    public NotAuthenticatedException() {
        super("La solicitud requiere credenciales válidas");
    }
}
