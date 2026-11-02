package bo.ucb.rrhh.reclutamiento.recruitment.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record TagRequest(
        @NotBlank @Size(max = 100) String name,
        @Size(max = 5000) String description,
        @NotBlank @Pattern(regexp = "^#[0-9A-Fa-f]{6}$") String colorHex
) {
}
