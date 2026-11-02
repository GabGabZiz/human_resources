package bo.ucb.rrhh.reclutamiento.candidate.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LanguageSkillRequest(
        @NotBlank @Size(max = 80) String languageName,
        @NotBlank @Size(max = 30) String readingLevel,
        @NotBlank @Size(max = 30) String writingLevel,
        @NotBlank @Size(max = 30) String speakingLevel
) {
}
