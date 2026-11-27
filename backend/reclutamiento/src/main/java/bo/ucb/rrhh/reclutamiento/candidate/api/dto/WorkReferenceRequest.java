package bo.ucb.rrhh.reclutamiento.candidate.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record WorkReferenceRequest(
        @NotBlank @Size(max = 200) String fullName,
        @Size(max = 150) String positionTitle,
        @Size(max = 200) String institution,
        @Size(max = 100) String employmentRelationship,
        @Size(max = 30) String phone,
        @Email @Size(max = 254) String email
) {
}
