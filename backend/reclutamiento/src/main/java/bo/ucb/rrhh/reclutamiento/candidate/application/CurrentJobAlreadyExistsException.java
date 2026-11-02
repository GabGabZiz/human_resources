package bo.ucb.rrhh.reclutamiento.candidate.application;

public class CurrentJobAlreadyExistsException extends RuntimeException {

    public CurrentJobAlreadyExistsException(Long resumeId) {
        super("El currículum con id " + resumeId + " ya tiene un empleo actual registrado");
    }
}
