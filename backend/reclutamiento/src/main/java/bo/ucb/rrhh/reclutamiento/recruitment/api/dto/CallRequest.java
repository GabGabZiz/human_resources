package bo.ucb.rrhh.reclutamiento.recruitment.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record CallRequest(
        @NotBlank @Size(max = 200) String title,
        @NotBlank @Size(max = 10000) String description,
        @NotBlank @Size(max = 10000) String requirements,
        @NotBlank @Size(max = 150) String unit,
        @NotNull LocalDate publicationDate,
        @NotNull LocalDate deadline,
        @NotBlank String state
) {
}
