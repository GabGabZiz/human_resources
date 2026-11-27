package bo.ucb.rrhh.reclutamiento.recruitment.api.dto;

import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public record TrioPreviewRequest(
        @NotEmpty List<Long> postulationIds
) {
}
