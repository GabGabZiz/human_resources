package bo.ucb.rrhh.reclutamiento.recruitment.api.dto;

import java.time.OffsetDateTime;
import java.util.List;
import java.math.BigDecimal;

public record RankingConfigurationResponse(
        Long id,
        String name,
        Integer version,
        String description,
        boolean active,
        String createdBy,
        OffsetDateTime createdAt,
        Long supersedesId,
        BigDecimal strengthThreshold,
        BigDecimal weaknessThreshold,
        BigDecimal minimumCompliancePercentage,
        List<TrioCriterionResponse> criteria
) {
}
