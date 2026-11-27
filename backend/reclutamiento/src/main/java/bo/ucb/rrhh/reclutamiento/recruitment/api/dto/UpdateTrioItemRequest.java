package bo.ucb.rrhh.reclutamiento.recruitment.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateTrioItemRequest(
        @NotBlank @Size(max = 10000) String comment
) {
}
