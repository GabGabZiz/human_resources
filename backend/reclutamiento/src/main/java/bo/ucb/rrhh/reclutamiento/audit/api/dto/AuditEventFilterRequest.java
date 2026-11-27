package bo.ucb.rrhh.reclutamiento.audit.api.dto;

import java.time.LocalDate;

public record AuditEventFilterRequest(
        String search,
        String module,
        String status,
        LocalDate from,
        LocalDate to
) {
}
