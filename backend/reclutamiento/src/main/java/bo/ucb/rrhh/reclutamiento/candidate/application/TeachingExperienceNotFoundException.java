package bo.ucb.rrhh.reclutamiento.candidate.application;

public class TeachingExperienceNotFoundException extends RuntimeException {

    public TeachingExperienceNotFoundException(Long id) {
        super("No se encontró la experiencia docente con id " + id);
    }
}
