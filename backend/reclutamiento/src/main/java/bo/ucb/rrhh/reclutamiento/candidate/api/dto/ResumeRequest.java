package bo.ucb.rrhh.reclutamiento.candidate.api.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record ResumeRequest(
        @NotNull @PastOrPresent LocalDate date,
        @Size(max = 150) String place,
        @Size(max = 5000) String comment
) {
}
