package bo.ucb.rrhh.reclutamiento.candidate.application;

import bo.ucb.rrhh.reclutamiento.candidate.domain.*;
import bo.ucb.rrhh.reclutamiento.candidate.repository.*;
import bo.ucb.rrhh.reclutamiento.shared.persistence.AuditMetadataProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

@Service
@RequiredArgsConstructor
public class UcbResumeImportService {

    private final UcbResumePdfParser parser;
    private final CandidateRepository candidateRepository;
    private final AuditMetadataProvider auditMetadataProvider;
    private final AcademicGradeRepository academicGradeRepository;
    private final LanguageSkillRepository languageSkillRepository;
    private final CurrentJobRepository currentJobRepository;
    private final ProfessionalExperienceRepository professionalExperienceRepository;
    private final TeachingExperienceRepository teachingExperienceRepository;
    private final CourseTaughtRepository courseTaughtRepository;
    private final PublicationRepository publicationRepository;
    private final PublicationTypeRepository publicationTypeRepository;
    private final AuditActivityRepository auditActivityRepository;
    private final AuditTypeRepository auditTypeRepository;
    private final DistinctionRepository distinctionRepository;
    private final DistinctionClassRepository distinctionClassRepository;
    private final DistinctionTypeRepository distinctionTypeRepository;
    private final AffiliationRepository affiliationRepository;
    private final WorkReferenceRepository workReferenceRepository;
    private final RelativeDeclarationRepository relativeDeclarationRepository;
    private final AcademicClassificationService academicClassificationService;

    public ResumeExtractionResult importInto(Resume resume, byte[] content) {
        return importInto(resume, parse(content));
    }

    public UcbResumeData parse(byte[] content) {
        return UcbResumeDataNormalizer.uppercaseExtractedText(parser.parse(content));
    }

    public Candidate createCandidate(UcbResumeData.Personal personal) {
        if (personal == null
                || personal.firstLastName() == null || personal.firstLastName().isBlank()
                || personal.names() == null || personal.names().isBlank()
                || personal.documentType() == null || personal.documentType().isBlank()
                || personal.documentNumber() == null || personal.documentNumber().isBlank()
                || personal.birthdate() == null
                || !personal.birthdate().isBefore(LocalDate.now())) {
            throw new InvalidUcbResumeFormatException(
                    "La hoja de vida no contiene todos los datos obligatorios para crear al candidato: "
                            + "nombre, primer apellido, documento y fecha de nacimiento"
            );
        }

        String documentType = limit(personal.documentType(), 30).toUpperCase(Locale.ROOT);
        String documentNumber = limit(personal.documentNumber(), 50);
        if (candidateRepository.existsByDocumentTypeAndDocumentNumber(documentType, documentNumber)) {
            throw new DuplicateCandidateException(documentType, documentNumber);
        }

        Candidate candidate = new Candidate();
        applyPersonalData(candidate, personal);
        auditMetadataProvider.applyTo(candidate);
        try {
            return candidateRepository.saveAndFlush(candidate);
        } catch (DataIntegrityViolationException exception) {
            throw new DuplicateCandidateException(documentType, documentNumber);
        }
    }

    public ResumeExtractionResult importInto(Resume resume, UcbResumeData data) {
        return importInto(resume, data, true);
    }

    public ResumeExtractionResult importReviewedInto(Resume resume, UcbResumeData data) {
        return importInto(resume, data, false);
    }

    private ResumeExtractionResult importInto(Resume resume, UcbResumeData data, boolean requireStructuredRecord) {
        List<String> warnings = new ArrayList<>(data.warnings());
        updateCandidate(resume.getCandidate(), data.personal(), warnings);
        int records = 0;

        records += saveAcademicGrades(resume, data.academicGrades());
        records += saveLanguages(resume, data.languages());
        records += saveCurrentJob(resume, data.currentJob());
        records += saveProfessionalExperiences(resume, data.professionalExperiences());
        records += saveTeachingExperiences(resume, data.teachingExperiences());
        records += saveCourses(resume, data.courses());
        records += savePublications(resume, data.publications());
        records += saveAuditActivities(resume, data.auditActivities());
        records += saveDistinctions(resume, data.distinctions());
        records += saveAffiliations(resume, data.affiliations());
        records += saveWorkReferences(resume, data.workReferences());
        records += saveRelatives(resume, data.relatives());

        if (requireStructuredRecord && records == 0) {
            throw new InvalidUcbResumeFormatException(
                    "El PDF tiene el encabezado UCB, pero no contiene datos estructurados utilizables"
            );
        }
        return new ResumeExtractionResult(records, List.copyOf(warnings));
    }

    private void updateCandidate(
            Candidate candidate,
            UcbResumeData.Personal personal,
            List<String> warnings
    ) {
        if (personal == null || personal.documentNumber() == null || personal.documentNumber().isBlank()) {
            warnings.add("No se actualizaron los datos personales porque no se encontró el número de documento.");
            return;
        }
        if (!documentKey(candidate.getDocumentNumber()).equals(documentKey(personal.documentNumber()))) {
            throw new ResumeCandidateMismatchException(
                    personal.documentNumber(),
                    candidate.getDocumentNumber()
            );
        }

        applyPersonalData(candidate, personal);
        candidateRepository.save(candidate);
    }

    private void applyPersonalData(Candidate candidate, UcbResumeData.Personal personal) {
        candidate.setFirstLastName(required(personal.firstLastName(), candidate.getFirstLastName(), 100));
        candidate.setSecondLastName(optional(personal.secondLastName(), candidate.getSecondLastName(), 100));
        candidate.setNames(required(personal.names(), candidate.getNames(), 150));
        candidate.setMarriedLastName(optional(personal.marriedLastName(), candidate.getMarriedLastName(), 100));
        candidate.setDocumentType(required(personal.documentType(), candidate.getDocumentType(), 30).toUpperCase(Locale.ROOT));
        candidate.setDocumentNumber(required(personal.documentNumber(), candidate.getDocumentNumber(), 50));
        candidate.setDocumentIssuedIn(optional(personal.documentIssuedIn(), candidate.getDocumentIssuedIn(), 50));
        candidate.setGender(optional(personal.gender(), candidate.getGender(), 30));
        candidate.setMaritalStatus(optional(personal.maritalStatus(), candidate.getMaritalStatus(), 30));
        if (personal.birthdate() != null) candidate.setBirthdate(personal.birthdate());
        candidate.setBirthPlace(optional(personal.birthPlace(), candidate.getBirthPlace(), 150));
        candidate.setNationality(optional(personal.nationality(), candidate.getNationality(), 80));
        candidate.setAddress(optional(personal.address(), candidate.getAddress(), 255));
        candidate.setZone(optional(personal.zone(), candidate.getZone(), 100));
        candidate.setPensionFund(optional(personal.pensionFund(), candidate.getPensionFund(), 100));
        candidate.setHomeTelephone(optional(personal.homeTelephone(), candidate.getHomeTelephone(), 30));
        candidate.setCellphone(optional(personal.cellphone(), candidate.getCellphone(), 30));
        String email = optional(personal.email(), candidate.getEmail(), 254);
        candidate.setEmail(email == null ? null : email.toLowerCase(Locale.ROOT));
    }

    private int saveAcademicGrades(Resume resume, List<UcbResumeData.AcademicGradeData> data) {
        List<AcademicGrade> entities = data.stream().map(value -> {
            AcademicGrade entity = new AcademicGrade();
            entity.setResume(resume);
            entity.setTitle(limit(value.title(), 200));
            entity.setInstitution(limit(value.institution(), 200));
            entity.setGrade(limit(value.grade(), 100));
            entity.setGraduationDate(value.date());
            AcademicClassificationService.Classification classification =
                    academicClassificationService.classify(value.title(), value.grade());
            entity.setAcademicLevel(classification.academicLevel());
            entity.setEducationType(classification.educationType());
            entity.setClassificationStatus(classification.status());
            entity.setClassificationConfidence(classification.confidence());
            return entity;
        }).toList();
        academicGradeRepository.saveAll(entities);
        return entities.size();
    }

    private int saveLanguages(Resume resume, List<UcbResumeData.LanguageData> data) {
        List<LanguageSkill> entities = data.stream().map(value -> {
            LanguageSkill entity = new LanguageSkill();
            entity.setResume(resume);
            entity.setLanguageName(limit(value.name(), 80));
            entity.setReadingLevel(limit(value.reading(), 30));
            entity.setWritingLevel(limit(value.writing(), 30));
            entity.setSpeakingLevel(limit(value.speaking(), 30));
            return entity;
        }).toList();
        languageSkillRepository.saveAll(entities);
        return entities.size();
    }

    private int saveCurrentJob(Resume resume, UcbResumeData.CurrentJobData value) {
        if (value == null
                || value.employer() == null || value.employer().isBlank()
                || value.position() == null || value.position().isBlank()
                || value.incorporationDate() == null) return 0;
        CurrentJob entity = new CurrentJob();
        entity.setResume(resume);
        entity.setEmployerName(limit(value.employer(), 200));
        entity.setPositionTitle(limit(value.position(), 150));
        entity.setOfficeTelephone(limitOrNull(value.phone(), 30));
        entity.setOfficeAddress(limitOrNull(value.address(), 255));
        entity.setIncorporationDate(value.incorporationDate());
        currentJobRepository.save(entity);
        return 1;
    }

    private int saveProfessionalExperiences(Resume resume, List<UcbResumeData.ProfessionalExperienceData> data) {
        List<ProfessionalExperience> entities = data.stream().map(value -> {
            ProfessionalExperience entity = new ProfessionalExperience();
            entity.setResume(resume);
            entity.setProfessionalStartDate(value.professionalStartDate());
            entity.setWorkPlace(limit(value.workPlace(), 200));
            entity.setPositionTitle(limit(value.position(), 150));
            entity.setStartDate(value.startDate());
            entity.setEndDate(value.endDate());
            return entity;
        }).toList();
        professionalExperienceRepository.saveAll(entities);
        return entities.size();
    }

    private int saveTeachingExperiences(Resume resume, List<UcbResumeData.TeachingExperienceData> data) {
        List<TeachingExperience> entities = data.stream().map(value -> {
            TeachingExperience entity = new TeachingExperience();
            entity.setResume(resume);
            entity.setTeachingStartDate(value.teachingStartDate());
            entity.setUcbTeachingStartDate(value.ucbTeachingStartDate());
            entity.setSubject(limit(value.subject(), 200));
            entity.setUniversity(limit(value.university(), 200));
            entity.setStartDate(value.startDate());
            entity.setEndDate(value.endDate());
            return entity;
        }).toList();
        teachingExperienceRepository.saveAll(entities);
        return entities.size();
    }

    private int saveCourses(Resume resume, List<UcbResumeData.CourseData> data) {
        List<CourseTaught> entities = data.stream().map(value -> {
            CourseTaught entity = new CourseTaught();
            entity.setResume(resume);
            entity.setTitle(limit(value.title(), 200));
            entity.setInstitution(limit(value.institution(), 200));
            entity.setCity(limitOrNull(value.city(), 100));
            entity.setCountry(limitOrNull(value.country(), 100));
            return entity;
        }).toList();
        courseTaughtRepository.saveAll(entities);
        return entities.size();
    }

    private int savePublications(Resume resume, List<UcbResumeData.PublicationData> data) {
        List<Publication> entities = data.stream().map(value -> {
            Publication entity = new Publication();
            entity.setResume(resume);
            entity.setType(catalog(publicationTypeRepository, value.type(), PublicationType::new));
            entity.setTitle(limit(value.title(), 300));
            entity.setPublicationPlace(limitOrNull(value.place(), 200));
            entity.setPublicationDate(value.date());
            return entity;
        }).toList();
        publicationRepository.saveAll(entities);
        return entities.size();
    }

    private int saveAuditActivities(Resume resume, List<UcbResumeData.AuditActivityData> data) {
        List<AuditActivity> entities = data.stream().map(value -> {
            AuditActivity entity = new AuditActivity();
            entity.setResume(resume);
            entity.setType(catalog(auditTypeRepository, value.type(), AuditType::new));
            entity.setTitle(limit(value.title(), 300));
            entity.setContractingOrganization(limit(value.organization(), 200));
            entity.setActivityDate(value.date());
            return entity;
        }).toList();
        auditActivityRepository.saveAll(entities);
        return entities.size();
    }

    private int saveDistinctions(Resume resume, List<UcbResumeData.DistinctionData> data) {
        List<Distinction> entities = data.stream().map(value -> {
            Distinction entity = new Distinction();
            entity.setResume(resume);
            entity.setDistinctionType(catalog(distinctionTypeRepository, value.type(), DistinctionType::new));
            entity.setDistinctionClass(catalog(
                    distinctionClassRepository,
                    value.distinctionClass(),
                    DistinctionClass::new
            ));
            entity.setOrganization(limit(value.organization(), 200));
            entity.setPlace(limitOrNull(value.place(), 200));
            entity.setDistinctionDate(value.date());
            return entity;
        }).toList();
        distinctionRepository.saveAll(entities);
        return entities.size();
    }

    private int saveAffiliations(Resume resume, List<UcbResumeData.AffiliationData> data) {
        List<Affiliation> entities = data.stream().map(value -> {
            Affiliation entity = new Affiliation();
            entity.setResume(resume);
            entity.setInstitution(limit(value.institution(), 200));
            entity.setCondition(limit(value.condition(), 100));
            entity.setDate(value.date());
            return entity;
        }).toList();
        affiliationRepository.saveAll(entities);
        return entities.size();
    }

    private int saveWorkReferences(Resume resume, List<UcbResumeData.WorkReferenceData> data) {
        List<WorkReference> entities = data.stream().map(value -> {
            WorkReference entity = new WorkReference();
            entity.setResume(resume);
            entity.setFullName(limit(value.fullName(), 200));
            entity.setPositionTitle(limitOrNull(value.position(), 150));
            entity.setInstitution(limitOrNull(value.institution(), 200));
            entity.setEmploymentRelationship(limitOrNull(value.relationship(), 100));
            entity.setPhone(limitOrNull(value.phone(), 30));
            entity.setEmail(limitOrNull(value.email(), 254));
            return entity;
        }).toList();
        workReferenceRepository.saveAll(entities);
        return entities.size();
    }

    private int saveRelatives(Resume resume, List<UcbResumeData.RelativeData> data) {
        List<RelativeDeclaration> entities = data.stream().map(value -> {
            RelativeDeclaration entity = new RelativeDeclaration();
            entity.setResume(resume);
            entity.setFullName(limit(value.fullName(), 200));
            entity.setPositionTitle(limitOrNull(value.position(), 150));
            entity.setEntryYear(value.entryYear());
            return entity;
        }).toList();
        relativeDeclarationRepository.saveAll(entities);
        return entities.size();
    }

    private <T extends NamedCatalog> T catalog(
            NamedCatalogRepository<T> repository,
            String title,
            Supplier<T> factory
    ) {
        String normalized = limit(title, 100);
        return repository.findByTitleIgnoreCase(normalized).orElseGet(() -> {
            T entry = factory.get();
            entry.setTitle(normalized);
            return repository.save(entry);
        });
    }

    private String documentKey(String value) {
        return value == null ? "" : value.replaceAll("[^A-Za-z0-9]", "").toUpperCase(Locale.ROOT);
    }

    private String required(String extracted, String fallback, int max) {
        return extracted == null || extracted.isBlank() ? limit(fallback, max) : limit(extracted, max);
    }

    private String optional(String extracted, String fallback, int max) {
        return extracted == null || extracted.isBlank() ? limitOrNull(fallback, max) : limit(extracted, max);
    }

    private String limit(String value, int max) {
        String normalized = value == null ? "" : value.replaceAll("\\s+", " ").trim();
        return normalized.length() <= max ? normalized : normalized.substring(0, max);
    }

    private String limitOrNull(String value, int max) {
        String normalized = limit(value, max);
        return normalized.isBlank() ? null : normalized;
    }
}
