package bo.ucb.rrhh.reclutamiento.candidate.application;

import org.springframework.core.io.Resource;

public record ResumeFileDownload(Resource resource, String fileName, long fileSize) {
}
