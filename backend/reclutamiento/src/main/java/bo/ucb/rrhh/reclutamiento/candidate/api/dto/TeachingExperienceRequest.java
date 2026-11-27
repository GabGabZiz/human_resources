package bo.ucb.rrhh.reclutamiento.candidate.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record TeachingExperienceRequest(
        @PastOrPresent LocalDate teachingStartDate,
        @PastOrPresent LocalDate ucbTeachingStartDate,
        @NotBlank @Size(max = 200) String subject,
        @NotBlank @Size(max = 200) String university,
        @NotNull @PastOrPresent LocalDate startDate,
        @PastOrPresent LocalDate endDate
) {
}
