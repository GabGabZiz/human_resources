package bo.ucb.rrhh.reclutamiento.security.api.dto;

import java.time.OffsetDateTime;

public record UserResponse(
        Long id,
        Long userTypeId,
        String userTypeName,
        String firstName,
        String lastName,
        String username,
        String email,
        String gender,
        Short failedAttempts,
        Boolean status,
        OffsetDateTime createdAt
) {
}
