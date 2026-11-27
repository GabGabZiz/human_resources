package bo.ucb.rrhh.reclutamiento.candidate.api.dto;

import bo.ucb.rrhh.reclutamiento.candidate.domain.CandidateDuplicateResolution;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ResolveCandidateDuplicateRequest(
        @NotNull CandidateDuplicateResolution resolution,
        Long primaryCandidateId,
        @Size(max = 100) String resolvedBy
) {
}
