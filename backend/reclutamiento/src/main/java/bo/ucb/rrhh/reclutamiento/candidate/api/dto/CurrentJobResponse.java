package bo.ucb.rrhh.reclutamiento.candidate.api.dto;

import java.time.LocalDate;

public record CurrentJobResponse(
        Long id,
        Long resumeId,
        String employerName,
        String positionTitle,
        String officeTelephone,
        String officeAddress,
        LocalDate incorporationDate
) {
}
