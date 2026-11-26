package bo.ucb.rrhh.reclutamiento.candidate.application;

public class InvalidUcbResumeFormatException extends RuntimeException {
    public InvalidUcbResumeFormatException(String message) {
        super(message);
    }

    public InvalidUcbResumeFormatException(String message, Throwable cause) {
        super(message, cause);
    }
}
