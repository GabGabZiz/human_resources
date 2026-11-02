package bo.ucb.rrhh.reclutamiento.recruitment.api.dto;

import java.time.LocalDate;

public record CallResponse(
        Long id,
        String title,
        String description,
        String requirements,
        String unit,
        LocalDate publicationDate,
        LocalDate deadline,
        String state
) {
}
