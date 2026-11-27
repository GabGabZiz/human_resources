package bo.ucb.rrhh.reclutamiento.recruitment.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record StateTransitionRequest(
        @NotBlank String state,
        @Size(max = 10000) String motive
) {
}
