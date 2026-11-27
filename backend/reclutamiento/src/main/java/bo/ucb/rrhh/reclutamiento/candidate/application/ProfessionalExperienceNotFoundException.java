package bo.ucb.rrhh.reclutamiento.candidate.application;

public class ProfessionalExperienceNotFoundException extends RuntimeException {

    public ProfessionalExperienceNotFoundException(Long id) {
        super("No se encontró la experiencia profesional con id " + id);
    }
}
