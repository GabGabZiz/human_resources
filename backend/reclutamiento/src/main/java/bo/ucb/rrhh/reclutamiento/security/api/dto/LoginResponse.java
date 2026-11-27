package bo.ucb.rrhh.reclutamiento.security.api.dto;

import java.time.OffsetDateTime;

public record LoginResponse(String token, OffsetDateTime expiresAt, UserResponse user) {}
