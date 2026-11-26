package bo.ucb.rrhh.reclutamiento.recruitment.api.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CallDocumentRequirementRequest(
        @NotBlank String code,
        @NotBlank @Size(max = 250) String label,
        Boolean required,
        @Size(max = 30) String formatVersion,
        @Min(0) Integer sortOrder
) {
}
