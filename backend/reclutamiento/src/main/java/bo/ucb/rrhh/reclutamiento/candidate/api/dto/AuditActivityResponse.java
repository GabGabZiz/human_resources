package bo.ucb.rrhh.reclutamiento.candidate.api.dto;

import java.time.LocalDate;

public record AuditActivityResponse(
        Long id,
        Long resumeId,
        Long auditTypeId,
        String auditType,
        String title,
        String contractingOrganization,
        LocalDate activityDate
) {
}
