package bo.ucb.rrhh.reclutamiento.candidate.application;

public class InvalidResumeFileException extends RuntimeException {
    public InvalidResumeFileException(String message) {
        super(message);
    }
}
