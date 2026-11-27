package bo.ucb.rrhh.reclutamiento.recruitment.api.dto;

import java.math.BigDecimal;
import java.util.Map;

public record CallReportResponse(
        Long callId,
        String callTitle,
        String callState,
        long totalPostulations,
        Map<String, Long> postulationsByState,
        BigDecimal averageRulesScore,
        long totalDocuments,
        long totalTrios,
        long completeTrios
) {
}
