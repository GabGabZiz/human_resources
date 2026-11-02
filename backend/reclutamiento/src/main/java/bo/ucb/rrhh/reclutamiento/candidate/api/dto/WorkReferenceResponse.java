package bo.ucb.rrhh.reclutamiento.candidate.api.dto;

public record WorkReferenceResponse(
        Long id,
        Long resumeId,
        String fullName,
        String positionTitle,
        String institution,
        String employmentRelationship,
        String phone,
        String email
) {
}
