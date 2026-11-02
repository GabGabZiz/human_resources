package bo.ucb.rrhh.reclutamiento.recruitment.api.dto;

import java.time.OffsetDateTime;

public record StateTransitionResponse(
        Long id,
        Long postulationId,
        String stateFrom,
        String stateTo,
        String motive,
        OffsetDateTime transitionDate
) {
}
