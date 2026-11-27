package bo.ucb.rrhh.reclutamiento.recruitment.api.dto;

import bo.ucb.rrhh.reclutamiento.recruitment.domain.ProfileArea;

import java.math.BigDecimal;
import java.util.List;

public record TrioSummaryResponse(
        Long trioId,
        int memberCount,
        BigDecimal averageCompliance,
        BigDecimal highestCompliance,
        BigDecimal lowestCompliance,
        int compliantMembers,
        BigDecimal minimumCompliancePercentage,
        BigDecimal strengthThreshold,
        BigDecimal weaknessThreshold,
        List<AreaSummary> strengths,
        List<AreaSummary> acceptableAreas,
        List<AreaSummary> weaknesses,
        List<MemberSummary> members,
        String narrative
) {
    public record AreaSummary(
            ProfileArea area,
            String label,
            BigDecimal averagePercentage
    ) {
    }

    public record MemberSummary(
            Long postulationId,
            String candidateName,
            BigDecimal compliance,
            boolean meetsMinimum,
            AreaSummary strongestArea,
            AreaSummary weakestArea
    ) {
    }
}
