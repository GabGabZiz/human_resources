package bo.ucb.rrhh.reclutamiento.candidate.application;

public class CurrentJobNotFoundException extends RuntimeException {

    public CurrentJobNotFoundException(Long resumeId) {
        super("El currículum con id " + resumeId + " no tiene un empleo actual registrado");
    }
}
