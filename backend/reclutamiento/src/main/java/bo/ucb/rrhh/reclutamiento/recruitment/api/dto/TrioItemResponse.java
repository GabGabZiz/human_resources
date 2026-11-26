package bo.ucb.rrhh.reclutamiento.recruitment.api.dto;

import java.math.BigDecimal;
import java.util.List;

public record TrioItemResponse(
        Long id,
        Long trioId,
        Long postulationId,
        Long candidateId,
        String candidateName,
        Long resumeId,
        String postulationState,
        BigDecimal score,
        BigDecimal profileCompletionPercentage,
        BigDecimal requirementCompliancePercentage,
        boolean mandatoryRequirementsMet,
        String comment,
        List<TrioCriterionResultResponse> criterionResults
) {
}
