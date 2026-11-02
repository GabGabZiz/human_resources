package bo.ucb.rrhh.reclutamiento.recruitment.api.dto;

import java.math.BigDecimal;

public record TrioItemResponse(
        Long id,
        Long trioId,
        Long postulationId,
        Long candidateId,
        String candidateName,
        Long resumeId,
        String postulationState,
        BigDecimal score,
        String comment
) {
}
