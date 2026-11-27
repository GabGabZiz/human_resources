package bo.ucb.rrhh.reclutamiento.recruitment.api.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CallAcademicRequirementRequest(
        @NotBlank String type,
        @NotBlank @Size(max = 500) String description,
        Boolean required,
        @Min(0) Integer sortOrder
) {
}
