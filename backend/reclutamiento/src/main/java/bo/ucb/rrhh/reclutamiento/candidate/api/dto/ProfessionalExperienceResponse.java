package bo.ucb.rrhh.reclutamiento.candidate.api.dto;

import java.time.LocalDate;

public record ProfessionalExperienceResponse(
        Long id,
        Long resumeId,
        LocalDate professionalStartDate,
        String workPlace,
        String positionTitle,
        LocalDate startDate,
        LocalDate endDate
) {
}
