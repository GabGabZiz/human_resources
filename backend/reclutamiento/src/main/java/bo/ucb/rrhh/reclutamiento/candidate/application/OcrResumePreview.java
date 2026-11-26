package bo.ucb.rrhh.reclutamiento.candidate.application;

import java.util.List;
import java.util.Map;

public record OcrResumePreview(
        UcbResumeData preview,
        List<Page> pages,
        Map<String, Integer> fieldConfidences,
        int overallConfidence,
        int rawOcrConfidence,
        boolean templateAssisted,
        List<String> selectedSections
) {
    public record Page(
            int number,
            String fileName,
            int confidence,
            int rawOcrConfidence,
            boolean templateAssisted,
            String text,
            String rawText
    ) {
    }
}
