package bo.ucb.rrhh.reclutamiento.candidate.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record AffiliationRequest(
        @NotBlank @Size(max = 200) String institution,
        @NotBlank @Size(max = 100) String condition,
        @NotNull @PastOrPresent LocalDate date
) {
}
