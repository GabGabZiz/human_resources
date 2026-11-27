package bo.ucb.rrhh.reclutamiento.recruitment.application;

import bo.ucb.rrhh.reclutamiento.candidate.domain.AcademicGrade;
import bo.ucb.rrhh.reclutamiento.candidate.domain.AcademicLevel;
import bo.ucb.rrhh.reclutamiento.candidate.domain.CandidateDocumentType;
import bo.ucb.rrhh.reclutamiento.candidate.domain.EducationType;
import bo.ucb.rrhh.reclutamiento.candidate.domain.ProfessionalExperience;
import bo.ucb.rrhh.reclutamiento.candidate.domain.TeachingExperience;
import bo.ucb.rrhh.reclutamiento.candidate.repository.AcademicGradeRepository;
import bo.ucb.rrhh.reclutamiento.candidate.repository.CandidateDocumentRepository;
import bo.ucb.rrhh.reclutamiento.candidate.repository.ProfessionalExperienceRepository;
import bo.ucb.rrhh.reclutamiento.candidate.repository.TeachingExperienceRepository;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.AcademicRequirementType;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.CallAcademicRequirement;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.CallDocumentCode;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.CallDocumentRequirement;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.CallForApplication;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.Postulation;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.Normalizer;
import java.time.Clock;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Function;

@Component
@RequiredArgsConstructor
public class CallRequirementComplianceCalculator {

    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100.00");
    private static final BigDecimal DAYS_PER_MONTH = new BigDecimal("30.436875");
    private static final Set<String> IGNORED_WORDS = Set.of(
            "de", "del", "la", "las", "los", "en", "y", "o", "para", "con",
            "titulo", "grado", "licenciatura", "profesional"
    );

    private final AcademicGradeRepository academicGradeRepository;
    private final ProfessionalExperienceRepository professionalExperienceRepository;
    private final TeachingExperienceRepository teachingExperienceRepository;
    private final CandidateDocumentRepository candidateDocumentRepository;
    private final Clock applicationClock;

    public ComplianceResult calculate(Postulation postulation) {
        CallForApplication call = postulation.getCallForApplication();
        Long resumeId = postulation.getResume().getId();
        Long candidateId = postulation.getResume().getCandidate().getId();
        List<AcademicGrade> grades = academicGradeRepository.findByResumeIdOrderByGraduationDateDesc(resumeId);
        List<RequirementResult> results = new ArrayList<>();

        addAcademicRequirements(results, call, grades, AcademicRequirementType.UNDERGRADUATE, true);
        addAcademicRequirements(results, call, grades, AcademicRequirementType.UNDERGRADUATE, false);
        addAcademicRequirements(results, call, grades, AcademicRequirementType.POSTGRADUATE, true);
        addAcademicRequirements(results, call, grades, AcademicRequirementType.POSTGRADUATE, false);

        if (call.getMinimumProfessionalExperienceMonths() > 0) {
            BigDecimal months = experienceMonths(
                    professionalExperienceRepository.findByResumeIdOrderByStartDateDesc(resumeId),
                    ProfessionalExperience::getStartDate,
                    ProfessionalExperience::getEndDate
            );
            int minimum = call.getMinimumProfessionalExperienceMonths();
            results.add(new RequirementResult(
                    "professional_experience",
                    "Experiencia profesional mínima: " + formatMonths(minimum),
                    true,
                    months.compareTo(BigDecimal.valueOf(minimum)) >= 0,
                    formatMonths(months.setScale(0, RoundingMode.DOWN).intValue()) + " registrados"
            ));
        }

        if (call.getMinimumTeachingExperienceMonths() > 0) {
            BigDecimal months = experienceMonths(
                    teachingExperienceRepository.findByResumeIdOrderByStartDateDesc(resumeId),
                    TeachingExperience::getStartDate,
                    TeachingExperience::getEndDate
            );
            int minimum = call.getMinimumTeachingExperienceMonths();
            results.add(new RequirementResult(
                    "teaching_experience",
                    "Experiencia docente mínima: " + formatMonths(minimum),
                    true,
                    months.compareTo(BigDecimal.valueOf(minimum)) >= 0,
                    formatMonths(months.setScale(0, RoundingMode.DOWN).intValue()) + " registrados"
            ));
        }

        if (call.isHigherEducationDiplomaRequired()) {
            AcademicGrade diploma = grades.stream().filter(this::isHigherEducationDiploma).findFirst().orElse(null);
            results.add(new RequirementResult(
                    "higher_education_diploma",
                    "Diplomado en Educación Superior o equivalente",
                    true,
                    diploma != null,
                    diploma == null ? "No registrado" : diploma.getTitle()
            ));
        }

        for (CallDocumentRequirement requirement : call.getDocumentRequirements()) {
            boolean met = hasDocument(postulation, candidateId, requirement.getCode());
            results.add(new RequirementResult(
                    "document_" + requirement.getCode().name().toLowerCase(Locale.ROOT),
                    requirement.getLabel(),
                    requirement.isRequired(),
                    met,
                    met ? "Documento registrado" : "Documento no registrado"
            ));
        }

        if (results.isEmpty()) {
            return new ComplianceResult(ONE_HUNDRED, true, List.of());
        }
        long met = results.stream().filter(RequirementResult::met).count();
        BigDecimal percentage = BigDecimal.valueOf(met)
                .multiply(ONE_HUNDRED)
                .divide(BigDecimal.valueOf(results.size()), 2, RoundingMode.HALF_UP);
        boolean mandatoryMet = results.stream().filter(RequirementResult::required).allMatch(RequirementResult::met);
        return new ComplianceResult(percentage, mandatoryMet, List.copyOf(results));
    }

    private void addAcademicRequirements(
            List<RequirementResult> results,
            CallForApplication call,
            List<AcademicGrade> grades,
            AcademicRequirementType type,
            boolean required
    ) {
        List<CallAcademicRequirement> alternatives = call.getAcademicRequirements().stream()
                .filter(requirement -> requirement.getType() == type && requirement.isRequired() == required)
                .toList();
        if (alternatives.isEmpty()) return;
        AcademicGrade match = grades.stream()
                .filter(grade -> academicTypeMatches(grade, type))
                .filter(grade -> alternatives.stream().anyMatch(requirement ->
                        textMatches(requirement.getDescription(), grade)))
                .findFirst().orElse(null);
        String alternativesLabel = alternatives.stream().map(CallAcademicRequirement::getDescription)
                .reduce((left, right) -> left + " / " + right).orElse("");
        String prefix = type == AcademicRequirementType.UNDERGRADUATE
                ? "Formación de pregrado" : "Formación de postgrado";
        results.add(new RequirementResult(
                "academic_" + type.name().toLowerCase(Locale.ROOT) + (required ? "_required" : "_desirable"),
                prefix + (required ? " indispensable: " : " deseable: ") + alternativesLabel,
                required,
                match != null,
                match == null ? "Sin coincidencia" : match.getTitle()
        ));
    }

    private boolean academicTypeMatches(AcademicGrade grade, AcademicRequirementType type) {
        if (type == AcademicRequirementType.UNDERGRADUATE) {
            return grade.getEducationType() == EducationType.FORMAL_DEGREE
                    && grade.getAcademicLevel() != null
                    && !grade.getAcademicLevel().isAtLeast(AcademicLevel.MASTER);
        }
        return (grade.getAcademicLevel() != null && grade.getAcademicLevel().isAtLeast(AcademicLevel.MASTER))
                || grade.getEducationType() == EducationType.SPECIALIZATION
                || grade.getEducationType() == EducationType.DIPLOMA;
    }

    private boolean textMatches(String requirement, AcademicGrade grade) {
        String expected = normalize(requirement);
        String actual = normalize(String.join(" ",
                safeText(grade.getTitle()), safeText(grade.getGrade()), safeText(grade.getInstitution())));
        if (expected.isBlank() || actual.isBlank()) return false;
        if (actual.contains(expected) || expected.contains(actual)) return true;
        Set<String> tokens = significantTokens(expected);
        if (tokens.isEmpty()) return false;
        long matches = tokens.stream().filter(actual::contains).count();
        return matches * 100 >= tokens.size() * 60;
    }

    private boolean isHigherEducationDiploma(AcademicGrade grade) {
        if (grade.getEducationType() != EducationType.DIPLOMA) return false;
        String text = normalize(safeText(grade.getTitle()) + " " + safeText(grade.getGrade()));
        return text.contains("educacion superior")
                || text.contains("docencia universitaria")
                || text.contains("educacion universitaria");
    }

    private boolean hasDocument(Postulation postulation, Long candidateId, CallDocumentCode code) {
        if (code == CallDocumentCode.UCB_RESUME) {
            return postulation.getResume().getStorageKey() != null;
        }
        return candidateDocumentRepository.existsByCandidateIdAndDocumentType(
                candidateId,
                CandidateDocumentType.valueOf(code.name())
        );
    }

    private <T> BigDecimal experienceMonths(
            List<T> experiences,
            Function<T, LocalDate> start,
            Function<T, LocalDate> end
    ) {
        LocalDate today = LocalDate.now(applicationClock);
        List<DateInterval> intervals = experiences.stream()
                .map(experience -> new DateInterval(start.apply(experience), end.apply(experience)))
                .filter(interval -> interval.start() != null)
                .map(interval -> new DateInterval(
                        interval.start(),
                        interval.end() == null || interval.end().isAfter(today) ? today : interval.end()
                ))
                .filter(interval -> !interval.end().isBefore(interval.start()))
                .sorted(Comparator.comparing(DateInterval::start))
                .toList();
        if (intervals.isEmpty()) return BigDecimal.ZERO.setScale(2);
        long days = 0;
        LocalDate currentStart = intervals.get(0).start();
        LocalDate currentEnd = intervals.get(0).end();
        for (DateInterval interval : intervals.subList(1, intervals.size())) {
            if (!interval.start().isAfter(currentEnd.plusDays(1))) {
                if (interval.end().isAfter(currentEnd)) currentEnd = interval.end();
            } else {
                days += ChronoUnit.DAYS.between(currentStart, currentEnd.plusDays(1));
                currentStart = interval.start();
                currentEnd = interval.end();
            }
        }
        days += ChronoUnit.DAYS.between(currentStart, currentEnd.plusDays(1));
        return BigDecimal.valueOf(days).divide(DAYS_PER_MONTH, 2, RoundingMode.HALF_UP);
    }

    private String formatMonths(int months) {
        int years = months / 12;
        int remaining = months % 12;
        if (years == 0) return months + (months == 1 ? " mes" : " meses");
        if (remaining == 0) return years + (years == 1 ? " año" : " años");
        return years + (years == 1 ? " año " : " años ") + remaining + (remaining == 1 ? " mes" : " meses");
    }

    private Set<String> significantTokens(String value) {
        Set<String> tokens = new LinkedHashSet<>();
        Arrays.stream(value.split("\\s+"))
                .filter(token -> token.length() > 2 && !IGNORED_WORDS.contains(token))
                .forEach(tokens::add);
        return tokens;
    }

    private String normalize(String value) {
        String withoutAccents = Normalizer.normalize(safeText(value), Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "");
        return withoutAccents.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", " ")
                .trim();
    }

    private String safeText(String value) {
        return value == null ? "" : value;
    }

    private record DateInterval(LocalDate start, LocalDate end) {
    }

    public record RequirementResult(String code, String label, boolean required, boolean met, String evidence) {
    }

    public record ComplianceResult(
            BigDecimal percentage,
            boolean mandatoryRequirementsMet,
            List<RequirementResult> requirements
    ) {
    }
}
