package bo.ucb.rrhh.reclutamiento.recruitment.api.dto;

public record CallAcademicRequirementResponse(
        Long id,
        String type,
        String description,
        boolean required,
        int sortOrder
) {
}
