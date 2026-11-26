package bo.ucb.rrhh.reclutamiento.recruitment.api.dto;

import java.time.OffsetDateTime;

public record TrioObservationResponse(
        Long id,
        String author,
        String text,
        OffsetDateTime createdAt
) {
}
