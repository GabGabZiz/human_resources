package bo.ucb.rrhh.reclutamiento.security.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateUserRequest(
        @NotNull Long userTypeId,
        @NotBlank @Size(max = 100) String firstName,
        @NotBlank @Size(max = 150) String lastName,
        @NotBlank @Size(max = 100) String username,
        @NotBlank @Email @Size(max = 254) String email,
        @Size(max = 30) String gender,
        @NotBlank @Size(min = 8, max = 72) String password,
        @NotNull Boolean status
) {
}
