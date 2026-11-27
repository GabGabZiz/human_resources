package bo.ucb.rrhh.reclutamiento.candidate.application;

public class CourseTaughtNotFoundException extends RuntimeException {

    public CourseTaughtNotFoundException(Long id) {
        super("No se encontró el curso impartido con id " + id);
    }
}
