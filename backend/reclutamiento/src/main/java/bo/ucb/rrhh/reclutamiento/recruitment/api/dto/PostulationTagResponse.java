package bo.ucb.rrhh.reclutamiento.recruitment.api.dto;

import java.time.OffsetDateTime;

public record PostulationTagResponse(
        Long postulationId,
        Long tagId,
        String name,
        String description,
        String colorHex,
        OffsetDateTime assignedAt
) {
}
