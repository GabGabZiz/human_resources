package bo.ucb.rrhh.reclutamiento.recruitment.application;

import bo.ucb.rrhh.reclutamiento.candidate.domain.Candidate;
import bo.ucb.rrhh.reclutamiento.candidate.domain.Resume;
import bo.ucb.rrhh.reclutamiento.candidate.repository.*;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.Postulation;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.ProfileArea;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.AttachedDocumentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProfileCompletionCalculatorTests {

    @Mock private AcademicGradeRepository academicGradeRepository;
    @Mock private LanguageSkillRepository languageSkillRepository;
    @Mock private CurrentJobRepository currentJobRepository;
    @Mock private ProfessionalExperienceRepository professionalExperienceRepository;
    @Mock private TeachingExperienceRepository teachingExperienceRepository;
    @Mock private CourseTaughtRepository courseTaughtRepository;
    @Mock private PublicationRepository publicationRepository;
    @Mock private DistinctionRepository distinctionRepository;
    @Mock private AffiliationRepository affiliationRepository;
    @Mock private WorkReferenceRepository workReferenceRepository;
    @Mock private RelativeDeclarationRepository relativeDeclarationRepository;
    @Mock private AuditActivityRepository auditActivityRepository;
    @Mock private AttachedDocumentRepository attachedDocumentRepository;

    @InjectMocks private ProfileCompletionCalculator calculator;

    @Test
    void calculatesWeightedCompletionFromResumeSections() {
        Candidate candidate = completeCandidate();
        Resume resume = new Resume();
        resume.setId(22L);
        resume.setCandidate(candidate);
        Postulation postulation = new Postulation();
        postulation.setId(33L);
        postulation.setResume(resume);

        when(academicGradeRepository.existsByResumeId(22L)).thenReturn(true);
        when(professionalExperienceRepository.existsByResumeId(22L)).thenReturn(true);
        when(attachedDocumentRepository.existsByPostulationId(33L)).thenReturn(true);

        List<ProfileCompletionCalculator.AreaResult> results = calculator.calculate(
                postulation,
                List.of(
                        criterion(ProfileArea.PERSONAL_DATA, 10),
                        criterion(ProfileArea.ACADEMIC_FORMATION, 20),
                        criterion(ProfileArea.PROFESSIONAL_EXPERIENCE, 30),
                        criterion(ProfileArea.LANGUAGES, 10),
                        criterion(ProfileArea.COURSES_AND_DISTINCTIONS, 10),
                        criterion(ProfileArea.REFERENCES, 10),
                        criterion(ProfileArea.DOCUMENTS, 10)
                )
        );

        assertThat(results).hasSize(7);
        assertThat(results.get(0).completionPercentage()).isEqualByComparingTo("100.00");
        assertThat(results.get(0).weightedScore()).isEqualByComparingTo("10.00");
        assertThat(results.stream()
                .map(ProfileCompletionCalculator.AreaResult::weightedScore)
                .reduce(BigDecimal.ZERO, BigDecimal::add))
                .isEqualByComparingTo("70.00");
    }

    private Candidate completeCandidate() {
        Candidate candidate = new Candidate();
        candidate.setNames("Ana");
        candidate.setFirstLastName("Pérez");
        candidate.setDocumentType("CI");
        candidate.setDocumentNumber("123456");
        candidate.setBirthdate(LocalDate.of(1990, 1, 1));
        candidate.setNationality("Boliviana");
        candidate.setEmail("ana@example.com");
        candidate.setAddress("La Paz");
        candidate.setGender("Femenino");
        candidate.setMaritalStatus("Soltera");
        return candidate;
    }

    private ProfileCompletionCalculator.CriterionDefinition criterion(ProfileArea area, int weight) {
        return new ProfileCompletionCalculator.CriterionDefinition(
                area, area.label(), BigDecimal.valueOf(weight)
        );
    }
}
