package bo.ucb.rrhh.reclutamiento.recruitment.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record TrioMemberRequest(
        @NotNull Long postulationId,
        @NotBlank @Size(max = 10000) String justification
) {
}
