package bo.ucb.rrhh.reclutamiento.recruitment.api.dto;

import java.util.Map;

public record DashboardReportResponse(
        long totalCandidates,
        long totalResumes,
        long totalCalls,
        Map<String, Long> callsByState,
        long totalPostulations,
        Map<String, Long> postulationsByState,
        long totalDocuments,
        long totalTrios,
        long completeTrios,
        long totalUsers
) {
}
