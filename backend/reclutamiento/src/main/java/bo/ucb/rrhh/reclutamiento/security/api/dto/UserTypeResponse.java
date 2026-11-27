package bo.ucb.rrhh.reclutamiento.security.api.dto;

import java.time.OffsetDateTime;

public record UserTypeResponse(
        Long id,
        String name,
        String description,
        Boolean status,
        OffsetDateTime createdAt
) {
}
