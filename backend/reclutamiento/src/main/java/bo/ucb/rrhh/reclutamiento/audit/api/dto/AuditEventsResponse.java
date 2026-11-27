package bo.ucb.rrhh.reclutamiento.audit.api.dto;

import java.util.List;

public record AuditEventsResponse(List<AuditEventResponse> logs, long total) {
}
