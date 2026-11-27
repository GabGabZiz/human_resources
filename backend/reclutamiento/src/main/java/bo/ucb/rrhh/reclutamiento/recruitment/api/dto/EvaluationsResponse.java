package bo.ucb.rrhh.reclutamiento.recruitment.api.dto;

import java.util.List;

public record EvaluationsResponse(
        List<EvaluationCriterionResponse> criteria,
        List<CandidateEvaluationResponse> evaluations,
        int total
) {
}
