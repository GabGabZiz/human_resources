package bo.ucb.rrhh.reclutamiento.candidate.application;

import java.time.LocalDate;
import java.util.List;

public record UcbResumeData(
        Personal personal,
        List<AcademicGradeData> academicGrades,
        List<LanguageData> languages,
        CurrentJobData currentJob,
        List<ProfessionalExperienceData> professionalExperiences,
        List<TeachingExperienceData> teachingExperiences,
        List<CourseData> courses,
        List<PublicationData> publications,
        List<AuditActivityData> auditActivities,
        List<DistinctionData> distinctions,
        List<AffiliationData> affiliations,
        List<WorkReferenceData> workReferences,
        List<RelativeData> relatives,
        List<String> warnings
) {
    public UcbResumeData {
        academicGrades = safe(academicGrades);
        languages = safe(languages);
        professionalExperiences = safe(professionalExperiences);
        teachingExperiences = safe(teachingExperiences);
        courses = safe(courses);
        publications = safe(publications);
        auditActivities = safe(auditActivities);
        distinctions = safe(distinctions);
        affiliations = safe(affiliations);
        workReferences = safe(workReferences);
        relatives = safe(relatives);
        warnings = safe(warnings);
    }

    private static <T> List<T> safe(List<T> values) {
        return values == null ? List.of() : List.copyOf(values);
    }

    public record Personal(
            String firstLastName,
            String secondLastName,
            String names,
            String marriedLastName,
            String documentType,
            String documentNumber,
            String documentIssuedIn,
            String gender,
            String maritalStatus,
            LocalDate birthdate,
            String birthPlace,
            String nationality,
            String address,
            String zone,
            String pensionFund,
            String homeTelephone,
            String cellphone,
            String email
    ) {
    }

    public record AcademicGradeData(String title, String institution, String grade, LocalDate date) {
    }

    public record LanguageData(String name, String reading, String writing, String speaking) {
    }

    public record CurrentJobData(
            String employer,
            String position,
            String phone,
            String address,
            LocalDate incorporationDate
    ) {
    }

    public record ProfessionalExperienceData(
            LocalDate professionalStartDate,
            String workPlace,
            String position,
            LocalDate startDate,
            LocalDate endDate
    ) {
    }

    public record TeachingExperienceData(
            LocalDate teachingStartDate,
            LocalDate ucbTeachingStartDate,
            String subject,
            String university,
            LocalDate startDate,
            LocalDate endDate
    ) {
    }

    public record CourseData(String title, String institution, String city, String country) {
    }

    public record PublicationData(String type, String title, String place, LocalDate date) {
    }

    public record AuditActivityData(String type, String title, String organization, LocalDate date) {
    }

    public record DistinctionData(String type, String distinctionClass, String organization, String place, LocalDate date) {
    }

    public record AffiliationData(String institution, String condition, LocalDate date) {
    }

    public record WorkReferenceData(
            String fullName,
            String position,
            String institution,
            String relationship,
            String phone,
            String email
    ) {
    }

    public record RelativeData(String fullName, String position, Short entryYear) {
    }
}
