package bo.ucb.rrhh.reclutamiento.candidate.application;

public class ResumeCandidateMismatchException extends RuntimeException {

    public ResumeCandidateMismatchException(String extractedDocument, String candidateDocument) {
        super(
                "El documento del PDF (" + extractedDocument
                        + ") no coincide con el candidato seleccionado (" + candidateDocument + ")"
        );
    }
}
