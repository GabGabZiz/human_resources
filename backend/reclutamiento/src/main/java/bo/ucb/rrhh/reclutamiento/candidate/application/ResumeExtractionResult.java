package bo.ucb.rrhh.reclutamiento.candidate.application;

import java.util.List;

public record ResumeExtractionResult(int extractedRecords, List<String> warnings) {
}
