package bo.ucb.rrhh.reclutamiento.recruitment.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record CreatePostulationRequest(
        @NotNull Long resumeId,
        @NotNull @PastOrPresent LocalDate receptionDate,
        @NotBlank @Size(max = 100) String source,
        @Size(max = 10000) String observations
) {
}
