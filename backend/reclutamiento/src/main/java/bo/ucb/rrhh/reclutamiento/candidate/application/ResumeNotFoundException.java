package bo.ucb.rrhh.reclutamiento.candidate.application;

public class ResumeNotFoundException extends RuntimeException {

    public ResumeNotFoundException(Long id) {
        super("No se encontró el currículum con id " + id);
    }
}
