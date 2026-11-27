package bo.ucb.rrhh.reclutamiento.candidate.application;

public class CandidateNotFoundException extends RuntimeException {

    public CandidateNotFoundException(Long id) {
        super("No se encontró el candidato con id " + id);
    }
}
