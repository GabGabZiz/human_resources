package bo.ucb.rrhh.reclutamiento.candidate.api.dto;

public record RelativeDeclarationResponse(
        Long id,
        Long resumeId,
        String fullName,
        String positionTitle,
        Short entryYear
) {
}
