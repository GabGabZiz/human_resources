package bo.ucb.rrhh.reclutamiento.recruitment.api.dto;

import java.time.OffsetDateTime;
import java.util.List;

public record DashboardAnalyticsResponse(
        List<CallOption> convocatories,
        Metrics metrics
) {
    public record CallOption(Long id, String title) {
    }

    public record Metrics(
            Long callId,
            String callTitle,
            OffsetDateTime updatedAt,
            String periodLabel,
            long totalApplicants,
            double averageProcessDays,
            long incompleteDocuments,
            double compliancePercent,
            long candidatesMeetingMinimum,
            double candidatesMeetingMinimumPercent,
            double minimumProfileCompletion,
            double averageProfileCompletion,
            List<StageMetric> stages,
            List<IncompleteItem> incompleteItems,
            List<CountPoint> monthlyApplications,
            List<StageTime> stageTimes,
            List<CountPoint> incompleteByStage
    ) {
    }

    public record StageMetric(
            String stage,
            String label,
            long count,
            double conversionPercent,
            double averageDays,
            long overdue,
            String responsible
    ) {
    }

    public record IncompleteItem(Long postulationId, String candidateName, List<String> missing) {
    }

    public record CountPoint(String label, long count) {
    }

    public record StageTime(String label, double currentDays, double previousDays) {
    }
}
