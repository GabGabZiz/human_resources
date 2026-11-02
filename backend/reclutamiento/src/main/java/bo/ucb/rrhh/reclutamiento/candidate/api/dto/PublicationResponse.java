package bo.ucb.rrhh.reclutamiento.candidate.api.dto;

import java.time.LocalDate;

public record PublicationResponse(
        Long id,
        Long resumeId,
        Long publicationTypeId,
        String publicationType,
        String title,
        String publicationPlace,
        LocalDate publicationDate
) {
}
