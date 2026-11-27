package bo.ucb.rrhh.reclutamiento.candidate.api.dto;

import java.time.LocalDate;

public record AffiliationResponse(
        Long id,
        Long resumeId,
        String institution,
        String condition,
        LocalDate date
) {
}
