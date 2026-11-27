package bo.ucb.rrhh.reclutamiento.candidate.application;

public class ResumeFileNotFoundException extends RuntimeException {
    public ResumeFileNotFoundException(Long resumeId) {
        super("La hoja de vida " + resumeId + " no tiene un archivo PDF adjunto");
    }
}
