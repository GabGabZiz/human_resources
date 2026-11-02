package bo.ucb.rrhh.reclutamiento.candidate.application;

public class PublicationNotFoundException extends RuntimeException {

    public PublicationNotFoundException(Long id) {
        super("No se encontró la publicación con id " + id);
    }
}
