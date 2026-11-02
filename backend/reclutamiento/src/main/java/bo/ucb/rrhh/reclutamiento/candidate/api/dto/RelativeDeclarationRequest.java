package bo.ucb.rrhh.reclutamiento.candidate.api.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RelativeDeclarationRequest(
        @NotBlank @Size(max = 200) String fullName,
        @Size(max = 150) String positionTitle,
        @Min(1900) @Max(2200) Short entryYear
) {
}
