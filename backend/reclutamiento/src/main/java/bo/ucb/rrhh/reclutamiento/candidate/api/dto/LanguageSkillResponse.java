package bo.ucb.rrhh.reclutamiento.candidate.api.dto;

public record LanguageSkillResponse(
        Long id,
        Long resumeId,
        String languageName,
        String readingLevel,
        String writingLevel,
        String speakingLevel
) {
}
