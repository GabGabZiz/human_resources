package bo.ucb.rrhh.reclutamiento.recruitment.api.dto;

public record CallRequirementResultResponse(
        String code,
        String label,
        boolean required,
        boolean met,
        String evidence
) {
}
