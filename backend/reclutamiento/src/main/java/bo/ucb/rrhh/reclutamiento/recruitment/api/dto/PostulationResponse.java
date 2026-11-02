package bo.ucb.rrhh.reclutamiento.recruitment.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

public record PostulationResponse(
        Long id,
        Long resumeId,
        Integer resumeVersion,
        Long candidateId,
        String candidateName,
        Long callId,
        String callTitle,
        LocalDate receptionDate,
        OffsetDateTime registerDate,
        String state,
        String source,
        BigDecimal rulesScore,
        String observations
) {
}
