package bo.ucb.rrhh.reclutamiento.recruitment.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TrioObservationRequest(
        @NotBlank @Size(max = 200) String author,
        @NotBlank @Size(max = 10000) String text
) {
}
