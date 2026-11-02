package bo.ucb.rrhh.reclutamiento.candidate.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record AuditActivityRequest(
        @NotNull @Positive Long auditTypeId,
        @NotBlank @Size(max = 300) String title,
        @NotBlank @Size(max = 200) String contractingOrganization,
        @NotNull @PastOrPresent LocalDate activityDate
) {
}
