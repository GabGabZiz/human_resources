package bo.ucb.rrhh.reclutamiento.candidate.api.dto;

import java.time.LocalDate;

public record TeachingExperienceResponse(
        Long id,
        Long resumeId,
        LocalDate teachingStartDate,
        LocalDate ucbTeachingStartDate,
        String subject,
        String university,
        LocalDate startDate,
        LocalDate endDate
) {
}
