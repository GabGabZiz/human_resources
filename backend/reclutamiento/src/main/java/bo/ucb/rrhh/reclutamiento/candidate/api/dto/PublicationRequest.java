package bo.ucb.rrhh.reclutamiento.candidate.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record PublicationRequest(
        @NotNull @Positive Long publicationTypeId,
        @NotBlank @Size(max = 300) String title,
        @Size(max = 200) String publicationPlace,
        @NotNull @PastOrPresent LocalDate publicationDate
) {
}
