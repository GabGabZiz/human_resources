package bo.ucb.rrhh.reclutamiento.candidate.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record DistinctionRequest(
        @NotNull @Positive Long distinctionClassId,
        @NotNull @Positive Long distinctionTypeId,
        @NotBlank @Size(max = 200) String organization,
        @Size(max = 200) String place,
        @NotNull @PastOrPresent LocalDate distinctionDate
) {
}
