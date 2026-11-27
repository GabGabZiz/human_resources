package bo.ucb.rrhh.reclutamiento.candidate.api.dto;

import java.time.OffsetDateTime;

public record CandidateDocumentResponse(
        Long id,
        Long candidateId,
        String type,
        String name,
        String contentType,
        long fileSize,
        OffsetDateTime uploadDate
) {
}
