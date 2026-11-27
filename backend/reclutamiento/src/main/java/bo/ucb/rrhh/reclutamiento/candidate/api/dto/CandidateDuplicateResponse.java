package bo.ucb.rrhh.reclutamiento.candidate.api.dto;

import java.time.OffsetDateTime;
import java.util.List;

public record CandidateDuplicateResponse(
        Long id,
        CandidateResponse candidateA,
        CandidateResponse candidateB,
        int score,
        List<String> reasons,
        String status,
        String resolution,
        Long primaryCandidateId,
        OffsetDateTime detectedAt,
        OffsetDateTime resolvedAt,
        String resolvedBy
) {
}
