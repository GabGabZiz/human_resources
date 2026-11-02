package bo.ucb.rrhh.reclutamiento.recruitment.api.dto;

import java.time.OffsetDateTime;

public record AttachedDocumentResponse(
        Long id,
        Long postulationId,
        Long documentTypeId,
        String documentTypeTitle,
        String name,
        String url,
        String contentHash,
        OffsetDateTime documentDate
) {
}
