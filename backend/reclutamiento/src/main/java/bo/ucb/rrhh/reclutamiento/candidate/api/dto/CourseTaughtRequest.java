package bo.ucb.rrhh.reclutamiento.candidate.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CourseTaughtRequest(
        @NotBlank @Size(max = 200) String title,
        @NotBlank @Size(max = 200) String institution,
        @Size(max = 100) String city,
        @Size(max = 100) String country
) {
}
