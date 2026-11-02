package bo.ucb.rrhh.reclutamiento.candidate.api.dto;

import java.time.LocalDate;

public record AcademicGradeResponse(
        Long id,
        Long resumeId,
        String title,
        String institution,
        String grade,
        LocalDate graduationDate
) {
}
