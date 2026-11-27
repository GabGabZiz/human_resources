package bo.ucb.rrhh.reclutamiento.recruitment.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AttachedDocumentRequest(
        @NotNull Long documentTypeId,
        @NotBlank @Size(max = 255) String name,
        @NotBlank @Size(max = 5000) String url,
        @NotBlank @Size(max = 255) String contentHash
) {
}
