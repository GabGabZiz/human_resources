package bo.ucb.rrhh.reclutamiento.candidate.application;

import org.springframework.core.io.Resource;

public record CandidateDocumentDownload(
        Resource resource,
        String fileName,
        String contentType,
        long fileSize
) {
}
