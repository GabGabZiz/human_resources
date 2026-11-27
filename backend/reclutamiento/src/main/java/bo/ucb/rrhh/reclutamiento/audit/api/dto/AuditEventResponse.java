package bo.ucb.rrhh.reclutamiento.audit.api.dto;

import bo.ucb.rrhh.reclutamiento.audit.domain.AuditEvent;
import bo.ucb.rrhh.reclutamiento.audit.web.AuditActionDescriptions;

import java.time.OffsetDateTime;
import java.util.Map;

public record AuditEventResponse(
        Long id,
        OffsetDateTime timestamp,
        String user,
        String action,
        String module,
        String status,
        String entity,
        String entityId,
        String requestId,
        String ipMasked,
        String context,
        Map<String, Object> before,
        Map<String, Object> after
) {
    public static AuditEventResponse from(AuditEvent event) {
        return new AuditEventResponse(
                event.getId(),
                event.getOccurredAt(),
                event.getUsername(),
                AuditActionDescriptions.describe(
                        event.getHttpMethod(),
                        event.getRequestPath(),
                        event.getEntityType(),
                        event.getEntityId(),
                        event.getHttpStatus()
                ),
                event.getModule(),
                event.getStatus().name().toLowerCase(),
                event.getEntityType(),
                event.getEntityId(),
                event.getRequestId(),
                event.getIpMasked(),
                event.getContext(),
                null,
                null
        );
    }

}
