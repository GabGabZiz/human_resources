package bo.ucb.rrhh.reclutamiento.candidate.application;

import bo.ucb.rrhh.reclutamiento.candidate.api.dto.LanguageSkillRequest;
import bo.ucb.rrhh.reclutamiento.candidate.api.dto.LanguageSkillResponse;
import bo.ucb.rrhh.reclutamiento.candidate.domain.LanguageSkill;
import bo.ucb.rrhh.reclutamiento.candidate.domain.Resume;
import bo.ucb.rrhh.reclutamiento.candidate.repository.LanguageSkillRepository;
import bo.ucb.rrhh.reclutamiento.candidate.repository.ResumeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LanguageSkillService {

    private final LanguageSkillRepository languageSkillRepository;
    private final ResumeRepository resumeRepository;

    @Transactional
    public LanguageSkillResponse create(Long resumeId, LanguageSkillRequest request) {
        Resume resume = resumeRepository.findById(resumeId)
                .orElseThrow(() -> new ResumeNotFoundException(resumeId));
        LanguageSkill languageSkill = new LanguageSkill();
        languageSkill.setResume(resume);
        applyFields(languageSkill, request);
        return toResponse(languageSkillRepository.saveAndFlush(languageSkill));
    }

    public LanguageSkillResponse findById(Long id) {
        return languageSkillRepository.findDetailsById(id)
                .map(this::toResponse)
                .orElseThrow(() -> new LanguageSkillNotFoundException(id));
    }

    public List<LanguageSkillResponse> findAllByResume(Long resumeId) {
        requireResume(resumeId);
        return languageSkillRepository.findByResumeIdOrderByLanguageNameAsc(resumeId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public LanguageSkillResponse update(Long id, LanguageSkillRequest request) {
        LanguageSkill languageSkill = languageSkillRepository.findDetailsById(id)
                .orElseThrow(() -> new LanguageSkillNotFoundException(id));
        applyFields(languageSkill, request);
        return toResponse(languageSkillRepository.saveAndFlush(languageSkill));
    }

    @Transactional
    public void delete(Long id) {
        LanguageSkill languageSkill = languageSkillRepository.findDetailsById(id)
                .orElseThrow(() -> new LanguageSkillNotFoundException(id));
        languageSkillRepository.delete(languageSkill);
        languageSkillRepository.flush();
    }

    private void requireResume(Long resumeId) {
        if (!resumeRepository.existsById(resumeId)) {
            throw new ResumeNotFoundException(resumeId);
        }
    }

    private void applyFields(LanguageSkill languageSkill, LanguageSkillRequest request) {
        languageSkill.setLanguageName(request.languageName().trim());
        languageSkill.setReadingLevel(normalizeLevel(request.readingLevel()));
        languageSkill.setWritingLevel(normalizeLevel(request.writingLevel()));
        languageSkill.setSpeakingLevel(normalizeLevel(request.speakingLevel()));
    }

    private String normalizeLevel(String value) {
        return value.trim().toUpperCase(Locale.ROOT);
    }

    private LanguageSkillResponse toResponse(LanguageSkill languageSkill) {
        return new LanguageSkillResponse(
                languageSkill.getId(),
                languageSkill.getResume().getId(),
                languageSkill.getLanguageName(),
                languageSkill.getReadingLevel(),
                languageSkill.getWritingLevel(),
                languageSkill.getSpeakingLevel()
        );
    }
}
