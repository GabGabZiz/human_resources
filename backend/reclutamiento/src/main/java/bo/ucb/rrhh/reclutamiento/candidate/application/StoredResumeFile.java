package bo.ucb.rrhh.reclutamiento.candidate.application;

public record StoredResumeFile(
        String fileName,
        String storageKey,
        String contentType,
        long fileSize,
        String contentHash
) {
}
