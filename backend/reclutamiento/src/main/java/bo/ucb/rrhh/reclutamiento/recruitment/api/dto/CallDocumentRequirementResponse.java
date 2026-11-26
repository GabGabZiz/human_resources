package bo.ucb.rrhh.reclutamiento.recruitment.api.dto;

public record CallDocumentRequirementResponse(
        Long id,
        String code,
        String label,
        boolean required,
        String formatVersion,
        int sortOrder
) {
}
