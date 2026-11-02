package bo.ucb.rrhh.reclutamiento.recruitment.api.dto;

import jakarta.validation.constraints.Size;

public record TrioRequest(
        @Size(max = 10000) String comments
) {
}
