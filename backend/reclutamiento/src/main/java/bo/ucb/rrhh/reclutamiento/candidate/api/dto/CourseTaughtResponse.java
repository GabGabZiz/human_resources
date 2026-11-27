package bo.ucb.rrhh.reclutamiento.candidate.api.dto;

public record CourseTaughtResponse(
        Long id,
        Long resumeId,
        String title,
        String institution,
        String city,
        String country
) {
}
