package bo.ucb.rrhh.reclutamiento.candidate.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record CurrentJobRequest(
        @NotBlank @Size(max = 200) String employerName,
        @NotBlank @Size(max = 150) String positionTitle,
        @Size(max = 30) String officeTelephone,
        @Size(max = 255) String officeAddress,
        @NotNull @PastOrPresent LocalDate incorporationDate
) {
}
