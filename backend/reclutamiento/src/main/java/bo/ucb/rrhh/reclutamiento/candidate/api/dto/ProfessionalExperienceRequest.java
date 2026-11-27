package bo.ucb.rrhh.reclutamiento.candidate.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record ProfessionalExperienceRequest(
        @PastOrPresent LocalDate professionalStartDate,
        @NotBlank @Size(max = 200) String workPlace,
        @NotBlank @Size(max = 150) String positionTitle,
        @NotNull @PastOrPresent LocalDate startDate,
        @PastOrPresent LocalDate endDate
) {
}
