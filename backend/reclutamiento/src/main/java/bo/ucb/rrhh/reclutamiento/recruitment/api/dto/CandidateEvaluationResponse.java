package bo.ucb.rrhh.reclutamiento.recruitment.api.dto;

import bo.ucb.rrhh.reclutamiento.recruitment.domain.EvaluationStatus;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Map;

public record CandidateEvaluationResponse(
        Long id,
        Long postulationId,
        Long callId,
        String candidateName,
        String callTitle,
        Map<String, BigDecimal> scores,
        BigDecimal totalScore,
        BigDecimal completionPercentage,
        BigDecimal requirementCompliancePercentage,
        boolean mandatoryRequirementsMet,
        Integer rank,
        String comment,
        String evaluator,
        EvaluationStatus status,
        OffsetDateTime updatedAt
) {
}
