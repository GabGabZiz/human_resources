package bo.ucb.rrhh.reclutamiento.candidate.api.dto;

import java.time.LocalDate;

public record DistinctionResponse(
        Long id,
        Long resumeId,
        Long distinctionClassId,
        String distinctionClass,
        Long distinctionTypeId,
        String distinctionType,
        String organization,
        String place,
        LocalDate distinctionDate
) {
}
