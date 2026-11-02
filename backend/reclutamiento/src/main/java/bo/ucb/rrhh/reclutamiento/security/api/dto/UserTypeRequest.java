package bo.ucb.rrhh.reclutamiento.security.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UserTypeRequest(
        @NotBlank @Size(max = 50)
        @Pattern(regexp = "^[A-Za-z][A-Za-z0-9_]*$") String name,
        @Size(max = 5000) String description,
        @NotNull Boolean status
) {
}
