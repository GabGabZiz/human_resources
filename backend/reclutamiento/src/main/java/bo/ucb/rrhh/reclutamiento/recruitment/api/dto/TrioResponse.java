package bo.ucb.rrhh.reclutamiento.recruitment.api.dto;

import java.time.OffsetDateTime;
import java.util.List;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.TrioStatus;
import java.math.BigDecimal;

public record TrioResponse(
        Long id,
        Long callId,
        String callTitle,
        String name,
        TrioStatus status,
        String createdBy,
        Integer version,
        OffsetDateTime generationDate,
        String comments,
        Long rankingConfigurationId,
        String rankingConfigurationName,
        Integer rankingConfigurationVersion,
        BigDecimal strengthThreshold,
        BigDecimal weaknessThreshold,
        BigDecimal minimumCompliancePercentage,
        int memberCount,
        boolean complete,
        List<TrioCriterionResponse> criteria,
        List<TrioItemResponse> items,
        List<TrioObservationResponse> observations
) {
}
