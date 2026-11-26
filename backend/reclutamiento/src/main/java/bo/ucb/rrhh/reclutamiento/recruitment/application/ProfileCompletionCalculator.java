package bo.ucb.rrhh.reclutamiento.recruitment.application;

import bo.ucb.rrhh.reclutamiento.candidate.domain.Candidate;
import bo.ucb.rrhh.reclutamiento.candidate.domain.Resume;
import bo.ucb.rrhh.reclutamiento.candidate.repository.AcademicGradeRepository;
import bo.ucb.rrhh.reclutamiento.candidate.repository.AffiliationRepository;
import bo.ucb.rrhh.reclutamiento.candidate.repository.AuditActivityRepository;
import bo.ucb.rrhh.reclutamiento.candidate.repository.CourseTaughtRepository;
import bo.ucb.rrhh.reclutamiento.candidate.repository.CurrentJobRepository;
import bo.ucb.rrhh.reclutamiento.candidate.repository.DistinctionRepository;
import bo.ucb.rrhh.reclutamiento.candidate.repository.LanguageSkillRepository;
import bo.ucb.rrhh.reclutamiento.candidate.repository.ProfessionalExperienceRepository;
import bo.ucb.rrhh.reclutamiento.candidate.repository.PublicationRepository;
import bo.ucb.rrhh.reclutamiento.candidate.repository.RelativeDeclarationRepository;
import bo.ucb.rrhh.reclutamiento.candidate.repository.TeachingExperienceRepository;
import bo.ucb.rrhh.reclutamiento.candidate.repository.WorkReferenceRepository;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.Postulation;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.EvaluationStatus;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.ProfileArea;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.AttachedDocumentRepository;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.CandidateEvaluationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Component
@RequiredArgsConstructor
public class ProfileCompletionCalculator {

    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100.00");
    private static final List<CriterionDefinition> DEFAULT_CRITERIA = List.of(
            criterion(ProfileArea.PERSONAL_DATA, "10.00"),
            criterion(ProfileArea.ACADEMIC_FORMATION, "20.00"),
            criterion(ProfileArea.PROFESSIONAL_EXPERIENCE, "30.00"),
            criterion(ProfileArea.LANGUAGES, "10.00"),
            criterion(ProfileArea.COURSES_AND_DISTINCTIONS, "10.00"),
            criterion(ProfileArea.REFERENCES, "10.00"),
            criterion(ProfileArea.DOCUMENTS, "10.00")
    );
    private static final List<CriterionDefinition> DEFAULT_TRIO_CRITERIA = List.of(
            criterion(ProfileArea.PERSONAL_DATA, "10.00"),
            criterion(ProfileArea.ACADEMIC_FORMATION, "15.00"),
            criterion(ProfileArea.PROFESSIONAL_EXPERIENCE, "20.00"),
            criterion(ProfileArea.LANGUAGES, "10.00"),
            criterion(ProfileArea.COURSES_AND_DISTINCTIONS, "10.00"),
            criterion(ProfileArea.REFERENCES, "10.00"),
            criterion(ProfileArea.DOCUMENTS, "5.00"),
            criterion(ProfileArea.EVALUATION_SCORE, "20.00")
    );

    private final AcademicGradeRepository academicGradeRepository;
    private final LanguageSkillRepository languageSkillRepository;
    private final CurrentJobRepository currentJobRepository;
    private final ProfessionalExperienceRepository professionalExperienceRepository;
    private final TeachingExperienceRepository teachingExperienceRepository;
    private final CourseTaughtRepository courseTaughtRepository;
    private final PublicationRepository publicationRepository;
    private final DistinctionRepository distinctionRepository;
    private final AffiliationRepository affiliationRepository;
    private final WorkReferenceRepository workReferenceRepository;
    private final RelativeDeclarationRepository relativeDeclarationRepository;
    private final AuditActivityRepository auditActivityRepository;
    private final AttachedDocumentRepository attachedDocumentRepository;
    private final CandidateEvaluationRepository candidateEvaluationRepository;

    public List<CriterionDefinition> defaultCriteria() {
        return DEFAULT_TRIO_CRITERIA;
    }

    public BigDecimal calculateDefaultTotal(Postulation postulation) {
        return calculate(postulation, DEFAULT_CRITERIA).stream()
                .map(AreaResult::weightedScore)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    public List<AreaResult> calculate(Postulation postulation, List<CriterionDefinition> criteria) {
        return criteria.stream()
                .map(criterion -> calculate(postulation, criterion))
                .toList();
    }

    private AreaResult calculate(Postulation postulation, CriterionDefinition criterion) {
        BigDecimal completion = completionFor(postulation, criterion.area());
        BigDecimal weighted = completion
                .multiply(criterion.weight())
                .divide(ONE_HUNDRED, 2, RoundingMode.HALF_UP);
        return new AreaResult(
                criterion.area(), criterion.label(), criterion.weight(), completion, weighted
        );
    }

    private BigDecimal completionFor(Postulation postulation, ProfileArea area) {
        Resume resume = postulation.getResume();
        Long resumeId = resume.getId();
        return switch (area) {
            case PERSONAL_DATA -> personalCompletion(resume.getCandidate());
            case ACADEMIC_FORMATION -> percentage(academicGradeRepository.existsByResumeId(resumeId));
            case LANGUAGES -> percentage(languageSkillRepository.existsByResumeId(resumeId));
            case PROFESSIONAL_EXPERIENCE -> percentage(
                    currentJobRepository.existsByResumeId(resumeId)
                            || professionalExperienceRepository.existsByResumeId(resumeId)
                            || teachingExperienceRepository.existsByResumeId(resumeId)
                            || courseTaughtRepository.existsByResumeId(resumeId)
            );
            case COURSES_AND_DISTINCTIONS -> percentage(
                    publicationRepository.existsByResumeId(resumeId)
                            || distinctionRepository.existsByResumeId(resumeId)
                            || affiliationRepository.existsByResumeId(resumeId)
                            || auditActivityRepository.existsByResumeId(resumeId)
            );
            case REFERENCES -> percentage(
                    workReferenceRepository.existsByResumeId(resumeId)
                            || relativeDeclarationRepository.existsByResumeId(resumeId)
            );
            case DOCUMENTS -> percentage(attachedDocumentRepository.existsByPostulationId(postulation.getId()));
            case EVALUATION_SCORE -> candidateEvaluationRepository.findById(postulation.getId())
                    .filter(evaluation -> evaluation.getStatus() == EvaluationStatus.COMPLETED)
                    .map(evaluation -> evaluation.getTotalScore().setScale(2, RoundingMode.HALF_UP))
                    .orElse(BigDecimal.ZERO.setScale(2));
        };
    }

    private BigDecimal personalCompletion(Candidate candidate) {
        boolean[] checks = {
                hasText(candidate.getNames()),
                hasText(candidate.getFirstLastName()),
                hasText(candidate.getDocumentType()) && hasText(candidate.getDocumentNumber()),
                candidate.getBirthdate() != null,
                hasText(candidate.getNationality()),
                hasText(candidate.getEmail()) || hasText(candidate.getCellphone())
                        || hasText(candidate.getHomeTelephone()),
                hasText(candidate.getAddress()),
                hasText(candidate.getGender()) && hasText(candidate.getMaritalStatus())
        };
        int completed = 0;
        for (boolean check : checks) {
            if (check) completed++;
        }
        return BigDecimal.valueOf(completed)
                .multiply(ONE_HUNDRED)
                .divide(BigDecimal.valueOf(checks.length), 2, RoundingMode.HALF_UP);
    }

    private BigDecimal percentage(boolean completed) {
        return completed ? ONE_HUNDRED : BigDecimal.ZERO.setScale(2);
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private static CriterionDefinition criterion(ProfileArea area, String weight) {
        return new CriterionDefinition(area, area.label(), new BigDecimal(weight));
    }

    public record CriterionDefinition(ProfileArea area, String label, BigDecimal weight) {
    }

    public record AreaResult(
            ProfileArea area,
            String label,
            BigDecimal weight,
            BigDecimal completionPercentage,
            BigDecimal weightedScore
    ) {
    }
}
