package bo.ucb.rrhh.reclutamiento.candidate.application;

public class LanguageSkillNotFoundException extends RuntimeException {

    public LanguageSkillNotFoundException(Long id) {
        super("No se encontró la competencia de idioma con id " + id);
    }
}
