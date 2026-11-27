package bo.ucb.rrhh.reclutamiento.recruitment.api.dto;

import java.math.BigDecimal;

public record EvaluationCriterionResponse(
        String id,
        String label,
        String description,
        BigDecimal weight
) {
}
