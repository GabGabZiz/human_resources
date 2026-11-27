package bo.ucb.rrhh.reclutamiento.candidate.application;

import java.util.Locale;

final class UcbResumeDataNormalizer {

    private static final Locale SPANISH = Locale.forLanguageTag("es-BO");

    private UcbResumeDataNormalizer() {
    }

    static UcbResumeData uppercaseExtractedText(UcbResumeData data) {
        if (data == null) return null;

        UcbResumeData.Personal personal = data.personal() == null ? null : new UcbResumeData.Personal(
                uppercase(data.personal().firstLastName()),
                uppercase(data.personal().secondLastName()),
                uppercase(data.personal().names()),
                uppercase(data.personal().marriedLastName()),
                uppercase(data.personal().documentType()),
                data.personal().documentNumber(),
                uppercase(data.personal().documentIssuedIn()),
                uppercase(data.personal().gender()),
                uppercase(data.personal().maritalStatus()),
                data.personal().birthdate(),
                uppercase(data.personal().birthPlace()),
                uppercase(data.personal().nationality()),
                uppercase(data.personal().address()),
                uppercase(data.personal().zone()),
                uppercase(data.personal().pensionFund()),
                data.personal().homeTelephone(),
                data.personal().cellphone(),
                data.personal().email()
        );

        return new UcbResumeData(
                personal,
                data.academicGrades().stream().map(value -> new UcbResumeData.AcademicGradeData(
                        uppercase(value.title()),
                        uppercase(value.institution()),
                        uppercase(value.grade()),
                        value.date()
                )).toList(),
                data.languages().stream().map(value -> new UcbResumeData.LanguageData(
                        uppercase(value.name()),
                        uppercase(value.reading()),
                        uppercase(value.writing()),
                        uppercase(value.speaking())
                )).toList(),
                data.currentJob() == null ? null : new UcbResumeData.CurrentJobData(
                        uppercase(data.currentJob().employer()),
                        uppercase(data.currentJob().position()),
                        data.currentJob().phone(),
                        uppercase(data.currentJob().address()),
                        data.currentJob().incorporationDate()
                ),
                data.professionalExperiences().stream().map(value -> new UcbResumeData.ProfessionalExperienceData(
                        value.professionalStartDate(),
                        uppercase(value.workPlace()),
                        uppercase(value.position()),
                        value.startDate(),
                        value.endDate()
                )).toList(),
                data.teachingExperiences().stream().map(value -> new UcbResumeData.TeachingExperienceData(
                        value.teachingStartDate(),
                        value.ucbTeachingStartDate(),
                        uppercase(value.subject()),
                        uppercase(value.university()),
                        value.startDate(),
                        value.endDate()
                )).toList(),
                data.courses().stream().map(UcbResumeDataNormalizer::normalizeCourse).toList(),
                data.publications().stream().map(value -> new UcbResumeData.PublicationData(
                        uppercase(value.type()),
                        uppercase(value.title()),
                        uppercase(value.place()),
                        value.date()
                )).toList(),
                data.auditActivities().stream().map(value -> new UcbResumeData.AuditActivityData(
                        uppercase(value.type()),
                        uppercase(value.title()),
                        uppercase(value.organization()),
                        value.date()
                )).toList(),
                data.distinctions().stream().map(value -> new UcbResumeData.DistinctionData(
                        uppercase(value.type()),
                        uppercase(value.distinctionClass()),
                        uppercase(value.organization()),
                        uppercase(value.place()),
                        value.date()
                )).toList(),
                data.affiliations().stream().map(value -> new UcbResumeData.AffiliationData(
                        uppercase(value.institution()),
                        uppercase(value.condition()),
                        value.date()
                )).toList(),
                data.workReferences().stream().map(value -> new UcbResumeData.WorkReferenceData(
                        uppercase(value.fullName()),
                        uppercase(value.position()),
                        uppercase(value.institution()),
                        uppercase(value.relationship()),
                        value.phone(),
                        value.email()
                )).toList(),
                data.relatives().stream().map(value -> new UcbResumeData.RelativeData(
                        uppercase(value.fullName()),
                        uppercase(value.position()),
                        value.entryYear()
                )).toList(),
                data.warnings()
        );
    }

    private static String uppercase(String value) {
        return value == null ? null : value.toUpperCase(SPANISH);
    }

    private static UcbResumeData.CourseData normalizeCourse(UcbResumeData.CourseData value) {
        Location location = splitLocation(value.city(), value.country());
        return new UcbResumeData.CourseData(
                uppercase(value.title()),
                uppercase(value.institution()),
                uppercase(location.city()),
                uppercase(location.country())
        );
    }

    private static Location splitLocation(String city, String country) {
        if (country != null && !country.isBlank()) return new Location(city, country);
        if (city == null || city.isBlank()) return new Location(city, country);

        int slash = city.lastIndexOf('/');
        int comma = city.lastIndexOf(',');
        int separator = slash > 0 ? slash : comma;
        if (separator <= 0 || separator >= city.length() - 1) return new Location(city, country);

        return new Location(
                city.substring(0, separator).trim(),
                city.substring(separator + 1).trim()
        );
    }

    private record Location(String city, String country) {
    }
}
