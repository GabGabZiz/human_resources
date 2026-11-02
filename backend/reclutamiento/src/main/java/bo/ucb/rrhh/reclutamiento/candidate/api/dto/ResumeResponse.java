package bo.ucb.rrhh.reclutamiento.candidate.api.dto;

import java.time.LocalDate;
import java.time.OffsetDateTime;

public record ResumeResponse(
        Long id,
        Long candidateId,
        String candidateName,
        Integer version,
        LocalDate date,
        String place,
        String comment,
        OffsetDateTime createdAt
) {
}
