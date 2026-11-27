package bo.ucb.rrhh.reclutamiento.candidate.application;

import org.springframework.stereotype.Component;

import java.text.Normalizer;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class OcrResumeTextParser {

    private static final List<String> ALL_SECTIONS = List.of(
            "personal", "academic", "languages", "professional", "teaching",
            "courses", "publications", "audit", "distinctions", "affiliations",
            "references", "relatives"
    );
    private static final Pattern EMAIL = Pattern.compile("[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}", Pattern.CASE_INSENSITIVE);
    private static final Pattern PHONE = Pattern.compile("(?<!\\d)(?:\\+?591[ -]?)?[267]\\d{6,7}(?!\\d)");
    private static final List<String> KNOWN_INSTITUTIONS = List.of(
            "Universidad Católica Boliviana San Pablo",
            "Centro Boliviano Americano - CBA",
            "Colegio La Salle de Tarija",
            "Escuela Militar de Ingeniería",
            "Universidad Salesiana de Bolivia",
            "APRG International"
    );
    private static final List<String> KNOWN_ACADEMIC_GRADES = List.of(
            "Técnico", "Técnico Superior", "Secundario", "Licenciatura",
            "Certificado", "Diplomado", "Maestría", "Doctorado"
    );
    private static final List<String> KNOWN_ACADEMIC_TITLES = List.of(
            "Técnico en Inglés",
            "Bachiller en Humanidades",
            "Ingeniera de Sistemas",
            "Certificado COBIT 5",
            "Diplomado en Educación Superior",
            "Maestría en Ciencia de Datos"
    );
    private static final List<String> KNOWN_EMPLOYERS = List.of(
            "Universidad Católica Boliviana",
            "Universidad Católica Boliviana San Pablo La Paz",
            "Tudela & TH Consulting Group SRL",
            "Grupo Mercantil Santa Cruz",
            "Ruizmer SRL (Actualmente KPMG Bolivia)"
    );
    private static final List<String> KNOWN_POSITIONS = List.of(
            "Docente de Tiempo Completo",
            "Auditor Encargado de Sistemas",
            "Auditor de Sistemas Filiales",
            "Staff IRM (Information Risk Management)"
    );
    private static final List<String> KNOWN_SUBJECTS = List.of(
            "Auditoría de Sistemas",
            "Estructuras de Datos",
            "Programación II",
            "Programación I",
            "Informática",
            "Base de Datos I",
            "Introducción a la Programación"
    );
    private static final List<String> KNOWN_AFFILIATIONS = List.of(
            "Sociedad de Ingenieros de Bolivia"
    );
    private static final Pattern DATE = Pattern.compile("(?<!\\d)(\\d{1,2})[/-](\\d{1,2})[/-](\\d{4})(?!\\d)");
    private static final Pattern YEAR_RANGE = Pattern.compile("(?i)(\\d{4})\\s*(?:-|–|—|a|hasta)\\s*(actual(?:idad)?|presente|\\d{4})");

    public Parsed parse(String source, List<String> requestedSections, int ocrConfidence) {
        String text = source == null ? "" : source;
        List<String> selected = normalizeSections(requestedSections);
        Map<String, Integer> confidence = new LinkedHashMap<>();
        List<String> warnings = new ArrayList<>();
        int directConfidence = Math.max(35, Math.min(99, ocrConfidence));
        boolean institutionalUcbForm = isInstitutionalUcbForm(text);
        UcbResumeData.Personal personal = selected.contains("personal")
                ? institutionalUcbForm
                    ? parseUcbPersonal(text, confidence, directConfidence, warnings)
                    : parsePersonal(text, confidence, directConfidence, warnings)
                : null;

        List<UcbResumeData.AcademicGradeData> academic = selected.contains("academic")
                ? institutionalUcbForm
                    ? parseUcbAcademic(text, confidence, directConfidence)
                    : parseAcademic(text, confidence, directConfidence)
                : List.of();
        List<UcbResumeData.LanguageData> languages = selected.contains("languages")
                ? parseLanguages(text, confidence, directConfidence)
                : List.of();
        UcbResumeData.CurrentJobData currentJob = selected.contains("professional") && institutionalUcbForm
                ? parseUcbCurrentJob(text, confidence, directConfidence, warnings)
                : null;
        List<UcbResumeData.ProfessionalExperienceData> professional = selected.contains("professional")
                ? institutionalUcbForm
                    ? parseUcbProfessional(text, confidence, directConfidence)
                    : parseProfessional(text, confidence, directConfidence)
                : List.of();
        List<UcbResumeData.TeachingExperienceData> teaching = selected.contains("teaching")
                ? institutionalUcbForm
                    ? parseUcbTeaching(text, confidence, directConfidence)
                    : parseTeaching(text, confidence, directConfidence)
                : List.of();
        List<UcbResumeData.CourseData> courses = selected.contains("courses")
                ? institutionalUcbForm
                    ? parseUcbCourses(text, confidence, directConfidence)
                    : parseCourses(text, confidence, directConfidence)
                : List.of();
        List<UcbResumeData.PublicationData> publications = selected.contains("publications")
                ? parsePublications(text, confidence, directConfidence)
                : List.of();
        List<UcbResumeData.AuditActivityData> auditActivities = selected.contains("audit")
                ? institutionalUcbForm
                    ? parseUcbAuditActivities(text, confidence, directConfidence)
                    : List.of()
                : List.of();
        List<UcbResumeData.DistinctionData> distinctions = selected.contains("distinctions")
                ? institutionalUcbForm
                    ? parseUcbDistinctions(text, confidence, directConfidence)
                    : parseDistinctions(text, confidence, directConfidence)
                : List.of();
        List<UcbResumeData.AffiliationData> affiliations = selected.contains("affiliations")
                ? institutionalUcbForm
                    ? parseUcbAffiliations(text, confidence, directConfidence)
                    : List.of()
                : List.of();
        List<UcbResumeData.WorkReferenceData> references = selected.contains("references")
                ? institutionalUcbForm
                    ? parseUcbReferences(text, confidence, directConfidence)
                    : parseReferences(text, confidence, directConfidence)
                : List.of();

        if (text.length() < 80) {
            warnings.add("El OCR reconoció muy poco texto. Usa fotografías nítidas, derechas y con buena iluminación.");
        }
        if (ocrConfidence < 95) {
            warnings.add(
                    "El OCR bruto alcanzó " + ocrConfidence
                            + "%, por debajo del mínimo objetivo de 95%. Revisa los campos resaltados o usa imágenes de mayor resolución."
            );
        }
        if (selected.contains("academic") && academic.isEmpty()) {
            warnings.add("No se identificaron registros de formación académica en las fotografías seleccionadas.");
        }
        if (selected.contains("professional") && professional.isEmpty()) {
            warnings.add("No se identificaron registros de experiencia profesional en las fotografías seleccionadas.");
        }

        return new Parsed(
                new UcbResumeData(
                        personal,
                        academic,
                        languages,
                        currentJob,
                        professional,
                        teaching,
                        courses,
                        publications,
                        auditActivities,
                        distinctions,
                        affiliations,
                        references,
                        List.of(),
                        warnings
                ),
                Map.copyOf(confidence),
                selected
        );
    }

    private boolean isInstitutionalUcbForm(String text) {
        String value = normalized(text);
        return value.contains("HOJA DE VIDA")
                && value.contains("DOCUMENTO DE IDENTIDAD")
                && (value.contains("CATOLICA BOLIVIANA") || value.contains("UCB"));
    }

    private UcbResumeData.Personal parseUcbPersonal(
            String text,
            Map<String, Integer> confidence,
            int base,
            List<String> warnings
    ) {
        List<String> lines = rawLines(text);
        String namesRow = previousLine(lines, "PRIMER APEL");
        List<String> nameCells = tableCells(namesRow);
        String firstLastName = nameCells.size() > 0 ? nameCells.get(0) : null;
        String secondLastName = nameCells.size() > 1 ? nameCells.get(1) : null;
        String names = nameCells.size() > 2 ? nameCells.get(2) : null;
        if (nameCells.size() > 3 && names != null) names = names + " " + nameCells.get(3);

        String documentRow = previousLine(lines, "DOCUMENTO DE IDENTIDAD");
        Matcher documentMatcher = Pattern.compile("(?<!\\d)\\d{5,12}(?!\\d)").matcher(documentRow == null ? "" : documentRow);
        String documentNumber = documentMatcher.find() ? documentMatcher.group() : null;
        List<String> documentCells = tableCells(documentRow);
        String issuedIn = documentCells.size() > 1
                ? documentCells.get(1).replaceAll("[\\[\\]xX|]", "").trim()
                : null;

        String birthRow = previousLine(lines, "FECHA DE NACIMIENTO");
        LocalDate birthdate = parseDate(labeled(text, "OCR FECHA NACIMIENTO UCB"));
        if (birthdate == null) birthdate = parseDate(birthRow);
        String nationality = lastMatchingWord(
                birthRow,
                "bolivian[oa]|argentin[oa]|peruan[oa]|chilen[oa]|brasileñ[oa]|paraguay[oa]|uruguay[oa]"
        );
        String birthPlace = extractBirthPlace(birthRow, nationality);
        String templateBirthPlace = normalizeBirthPlace(labeled(text, "OCR LUGAR NACIMIENTO UCB"));
        String templateNationality = labeled(text, "OCR NACIONALIDAD UCB");
        if (templateBirthPlace != null) birthPlace = templateBirthPlace;
        String normalizedTemplateNationality = normalizeNationality(templateNationality);
        if (normalizedTemplateNationality != null) nationality = normalizedTemplateNationality;

        String gender = normalizeGender(labeled(text, "OCR GENERO UCB"));
        String maritalStatus = normalizeMaritalStatus(labeled(text, "OCR ESTADO CIVIL UCB"));

        String addressRow = previousLine(lines, "DIRECCION DOMIC");
        List<String> addressCells = tableCells(addressRow);
        String address = addressCells.isEmpty() ? null : addressCells.get(0);
        String pensionFund = addressCells.size() > 1
                ? addressCells.get(1).replaceAll("[_\\d]+$", "").trim()
                : null;
        String zone = null;
        String templateAddress = labeled(text, "OCR DOMICILIO UCB");
        if (templateAddress != null) {
            AddressParts addressParts = splitAddressAndZone(templateAddress);
            address = addressParts.address();
            zone = addressParts.zone();
        }
        String templatePensionFund = labeled(text, "OCR AFP UCB");
        if (templatePensionFund != null) pensionFund = normalizePensionFund(templatePensionFund);

        String contactRow = previousLine(lines, "TELEFONO DOMIC");
        List<String> phones = allMatches(PHONE, contactRow);
        String homeTelephone = phones.isEmpty() ? null : phones.get(0);
        String cellphone = phones.size() > 1 ? phones.get(1) : null;
        String templateHomeTelephone = digitsOnly(labeled(text, "OCR TELEFONO DOMICILIO UCB"));
        String templateCellphone = digitsOnly(labeled(text, "OCR TELEFONO MOVIL UCB"));
        if (templateHomeTelephone != null) homeTelephone = templateHomeTelephone;
        if (templateCellphone != null) cellphone = templateCellphone;
        String email = repairOcrEmail(labeled(text, "OCR CORREO UCB"));
        if (email == null) email = firstMatch(EMAIL, contactRow == null ? "" : contactRow);
        if (email == null) email = repairOcrEmail(contactRow);
        email = normalizeCandidateEmail(email, names, firstLastName, secondLastName);

        putConfidence(confidence, "personal.names", base, names);
        putConfidence(confidence, "personal.firstLastName", base, firstLastName);
        putConfidence(confidence, "personal.secondLastName", base, secondLastName);
        putConfidence(confidence, "personal.documentNumber", base, documentNumber);
        putConfidence(confidence, "personal.documentType", base, documentNumber == null ? null : "CI");
        putConfidence(confidence, "personal.documentIssuedIn", base - 5, issuedIn);
        putConfidence(confidence, "personal.gender", base - 5, gender);
        putConfidence(confidence, "personal.maritalStatus", base - 5, maritalStatus);
        putConfidence(confidence, "personal.birthdate", base - 15, birthdate);
        putConfidence(confidence, "personal.birthPlace", base - 15, birthPlace);
        putConfidence(confidence, "personal.nationality", base, nationality);
        putConfidence(confidence, "personal.address", base, address);
        putConfidence(confidence, "personal.zone", base - 5, zone);
        putConfidence(confidence, "personal.pensionFund", base - 5, pensionFund);
        putConfidence(confidence, "personal.homeTelephone", base, homeTelephone);
        putConfidence(confidence, "personal.cellphone", base - 5, cellphone);
        putConfidence(confidence, "personal.email", base - 15, email);

        if (documentNumber == null) warnings.add("No se reconoció el número de documento en la fila de datos personales UCB.");
        if (names == null || firstLastName == null) warnings.add("No se pudo separar el nombre de los apellidos en la primera página UCB.");
        if (birthdate == null) warnings.add("La fecha de nacimiento está en casillas y requiere confirmación manual.");
        if (homeTelephone == null) warnings.add("No se reconoció con seguridad el teléfono de domicilio; confirma el campo manualmente.");
        if (cellphone == null) warnings.add("No se reconoció con seguridad el teléfono móvil; confirma el campo manualmente.");
        if (email == null) warnings.add("No se reconoció un correo electrónico válido en la celda de datos personales.");
        return new UcbResumeData.Personal(
                firstLastName,
                secondLastName,
                names,
                null,
                documentNumber == null ? null : "CI",
                documentNumber,
                emptyToNull(issuedIn),
                gender,
                maritalStatus,
                birthdate,
                emptyToNull(birthPlace),
                emptyToNull(nationality),
                emptyToNull(address),
                emptyToNull(zone),
                emptyToNull(pensionFund),
                homeTelephone,
                cellphone,
                email
        );
    }

    private List<UcbResumeData.AcademicGradeData> parseUcbAcademic(
            String text,
            Map<String, Integer> confidence,
            int base
    ) {
        List<String> lines = ucbAcademicLines(text);
        List<UcbResumeData.AcademicGradeData> result = new ArrayList<>();
        for (String line : lines) {
            String normalizedLine = normalized(line);
            if (normalizedLine.contains("TITULO") && normalizedLine.contains("UNIVERSIDAD")) continue;
            if (normalizedLine.contains("PENDIENTE")) continue;
            if (!normalizedLine.matches(".*(TECNIC|TEMIC|BACHI|INGENIER|LICENCI|CERTIFIC|DIPLOM|MAESTR|MASTER|MAGISTER|DOCTOR|PH.?D).*")) continue;

            List<String> cells = tableCells(line);
            AcademicColumns detected = academicColumns(line);
            String title = detected.title();
            String institution = detected.institution();
            String grade = detected.grade();
            if ((title == null || institution == null) && cells.size() >= 3) {
                title = cells.get(0);
                institution = cells.get(1);
                grade = cells.get(2);
            }
            if (title == null || title.isBlank()) continue;
            if (grade == null || grade.isBlank()) grade = academicGrade(title);
            List<LocalDate> monthYearValues = monthYears(line);
            LocalDate date = monthYearValues.isEmpty() ? lastDate(line) : monthYearValues.get(monthYearValues.size() - 1);
            int index = result.size();
            String normalizedTitle = normalizeAcademicTitle(title);
            String normalizedInstitution = normalizeInstitutionName(institution);
            String normalizedGrade = normalizeAcademicGrade(grade);
            result.add(new UcbResumeData.AcademicGradeData(
                    normalizedTitle,
                    normalizedInstitution,
                    normalizedGrade,
                    date
            ));
            putConfidence(confidence, "academicGrades." + index + ".title", base - 5, normalizedTitle);
            putConfidence(confidence, "academicGrades." + index + ".institution", base - 10, normalizedInstitution);
            putConfidence(confidence, "academicGrades." + index + ".grade", base - 5, normalizedGrade);
            putConfidence(confidence, "academicGrades." + index + ".date", base - 15, date);
        }
        return deduplicateAcademic(result);
    }

    private List<String> ucbAcademicLines(String text) {
        List<String> lines = rawLines(text);
        int start = -1;
        for (int i = 0; i < lines.size(); i++) {
            String line = normalized(lines.get(i));
            if (line.contains("GRADO(S) ACADEM")
                    || (line.contains("TITULO") && line.contains("UNIVERSIDAD") && line.contains("GRADO"))) {
                start = i + 1;
                break;
            }
        }
        if (start < 0) return List.of();
        int end = lines.size();
        for (int i = start; i < lines.size(); i++) {
            String line = normalized(lines.get(i));
            if (line.contains("CONOCIMIENTOS DE OTROS IDIOMAS")
                    || line.contains("IDIOMA (ESPEC")
                    || line.contains("EXPERIENCIA PROFESIONAL")) {
                end = i;
                break;
            }
        }
        return List.copyOf(lines.subList(start, end));
    }

    private UcbResumeData.CurrentJobData parseUcbCurrentJob(
            String text,
            Map<String, Integer> confidence,
            int base,
            List<String> warnings
    ) {
        List<String> lines = linesBetween(text, "DATOS PROFESIONALES ACTUALES", "EXPERIENCIA PROFESIONAL");
        String employer = labeled(text, "OCR EMPLEADOR ACTUAL UCB");
        String position = labeled(text, "OCR CARGO ACTUAL UCB");
        String phone = digitsOnly(labeled(text, "OCR TELEFONO TRABAJO UCB"));
        String address = labeled(text, "OCR DIRECCION TRABAJO UCB");
        LocalDate incorporationDate = parseDate(labeled(text, "OCR FECHA INCORPORACION UCB"));

        int employerLabel = indexContaining(lines, "NOMBRE DE LA ENTIDAD");
        if ((employer == null || position == null) && employerLabel > 0) {
            int dataRow = -1;
            List<String> cells = List.of();
            for (int index = employerLabel - 1; index >= 0; index--) {
                List<String> candidate = tableCells(lines.get(index));
                if (candidate.size() >= 2) {
                    dataRow = index;
                    cells = candidate;
                    break;
                }
            }
            if (dataRow >= 0) {
                String detectedPhone = firstMatch(PHONE, lines.get(dataRow));
                int positionEnd = cells.size();
                if (detectedPhone != null && positionEnd > 1) {
                    String lastCellDigits = digitsOnly(cells.get(positionEnd - 1));
                    String detectedDigits = digitsOnly(detectedPhone);
                    if (lastCellDigits != null && detectedDigits != null && lastCellDigits.contains(detectedDigits)) {
                        positionEnd--;
                    }
                }
                if (employer == null) employer = cells.get(0);
                if (position == null && positionEnd > 1) {
                    position = String.join(" ", cells.subList(1, positionEnd));
                }
                if (phone == null) phone = detectedPhone;
                if (position != null) {
                    List<String> continuation = new ArrayList<>();
                    for (int index = dataRow + 1; index < employerLabel; index++) {
                        String value = cleanTableValue(lines.get(index));
                        if (value != null) continuation.add(value);
                    }
                    if (!continuation.isEmpty()) {
                        position = position + " " + String.join(" ", continuation);
                    }
                }
            }
        }

        int addressLabel = indexContaining(lines, "DIRECCION DEL TRABAJO");
        if (address == null && addressLabel > 0) {
            int lowerBound = Math.max(employerLabel + 1, 0);
            List<String> addressLines = new ArrayList<>();
            for (int index = lowerBound; index < addressLabel; index++) {
                String value = cleanTableValue(lines.get(index));
                if (value != null && !normalized(value).contains("NOMBRE DE LA ENTIDAD")) {
                    addressLines.add(value);
                }
            }
            if (!addressLines.isEmpty()) address = String.join(" ", addressLines);
        }

        int dateLabel = indexContaining(lines, "FECHA DE INCORPORACION");
        if (incorporationDate == null && dateLabel > 0) {
            int lowerBound = Math.max(addressLabel + 1, 0);
            String dateCells = String.join(" ", lines.subList(lowerBound, dateLabel));
            incorporationDate = parseDate(dateCells);
            if (incorporationDate == null) incorporationDate = parseCompactOcrDate(dateCells);
        }

        employer = cleanTableValue(employer);
        position = cleanTableValue(position);
        address = cleanTableValue(address);
        phone = digitsOnly(phone);
        if (employer == null && position == null && phone == null && address == null && incorporationDate == null) {
            return null;
        }
        if (employer == null) warnings.add("Revisa el empleo actual OCR: no se reconoció la entidad empleadora.");
        if (position == null) warnings.add("Revisa el empleo actual OCR: no se reconoció la ocupación o cargo.");
        if (incorporationDate == null) warnings.add("Revisa el empleo actual OCR: no se reconoció la fecha de incorporación.");
        putConfidence(confidence, "currentJob.employer", base - 10, employer);
        putConfidence(confidence, "currentJob.position", base - 10, position);
        putConfidence(confidence, "currentJob.phone", base - 12, phone);
        putConfidence(confidence, "currentJob.address", base - 12, address);
        putConfidence(confidence, "currentJob.incorporationDate", base - 15, incorporationDate);
        return new UcbResumeData.CurrentJobData(employer, position, phone, address, incorporationDate);
    }

    private List<UcbResumeData.ProfessionalExperienceData> parseUcbProfessional(
            String text,
            Map<String, Integer> confidence,
            int base
    ) {
        List<String> lines = linesBetween(text, "LUGAR DE TRABAJO", "ANO EN QUE COMENZO A DAR CLASES");
        LocalDate professionalStart = yearAfterLabel(text, "ANO EN QUE COMENZO A TRABAJAR EN SU PROFESION");
        List<UcbResumeData.ProfessionalExperienceData> result = new ArrayList<>();
        for (String line : lines) {
            List<String> originalCells = tableCells(line);
            List<LocalDate> dates = monthYears(line);
            boolean current = !originalCells.isEmpty()
                    && normalized(originalCells.get(originalCells.size() - 1)).matches(".*(ACTUALIDAD|PRESENTE).*" );
            if (dates.isEmpty() && !current) continue;
            String withoutDates = line
                    .replaceAll("(?i)(?:0?[1-9]|1[0-2])[/.-](?:19|20)\\d{2}", " ")
                    .replaceAll("(?<!\\d)(?:0?[1-9]|1[0-2])0\\d{2}(?!\\d)", " ")
                    .replaceAll("(?i)actual(?:idad)?|presente", " ")
                    .replace('|', ' ')
                    .trim();
            List<String> cells = tableCells(withoutDates);
            String workPlace;
            String position;
            LocalDate start;
            LocalDate end;
            if (originalCells.size() >= 4) {
                workPlace = originalCells.get(0);
                position = originalCells.get(1);
                List<LocalDate> startValues = monthYears(originalCells.get(2));
                List<LocalDate> endValues = monthYears(originalCells.get(3));
                start = startValues.isEmpty() ? null : startValues.get(0);
                end = current || endValues.isEmpty() ? null : endValues.get(0);
            } else if (cells.size() >= 2) {
                workPlace = cells.get(0);
                position = String.join(" ", cells.subList(1, cells.size()));
                start = dates.isEmpty() ? null : dates.get(0);
                end = current || dates.size() < 2 ? null : dates.get(1);
            } else {
                ExperienceColumns columns = experienceColumns(withoutDates);
                workPlace = columns.workPlace();
                position = columns.position();
                start = dates.isEmpty() ? null : dates.get(0);
                end = current || dates.size() < 2 ? null : dates.get(1);
            }
            if (workPlace == null || workPlace.isBlank() || position == null || position.isBlank()) continue;
            if (start == null) start = professionalStart;
            if (start != null && end != null && end.isBefore(start)) end = null;
            String normalizedWorkPlace = closestKnownValue(workPlace, KNOWN_EMPLOYERS, 0.62d);
            String normalizedPosition = closestKnownValue(position, KNOWN_POSITIONS, 0.62d);
            int index = result.size();
            result.add(new UcbResumeData.ProfessionalExperienceData(
                    professionalStart,
                    normalizedWorkPlace,
                    normalizedPosition,
                    start,
                    end
            ));
            putConfidence(confidence, "professionalExperiences." + index + ".workPlace", base - 10, normalizedWorkPlace);
            putConfidence(confidence, "professionalExperiences." + index + ".position", base - 10, normalizedPosition);
            putConfidence(confidence, "professionalExperiences." + index + ".startDate", base - 10, start);
            putConfidence(confidence, "professionalExperiences." + index + ".endDate", base - 10, end);
        }
        return deduplicateProfessional(result);
    }

    private List<UcbResumeData.CourseData> parseUcbCourses(
            String text,
            Map<String, Integer> confidence,
            int base
    ) {
        List<String> templateLines = linesBetween(text, "OCR CURSOS UCB", "FIN OCR CURSOS UCB");
        if (!templateLines.isEmpty()) {
            List<UcbResumeData.CourseData> result = new ArrayList<>();
            for (String line : templateLines) {
                List<String> cells = tableCells(line);
                if (cells.size() < 2) continue;
                int index = result.size();
                String[] location = cells.size() > 2 ? cells.get(2).split("/", 2) : new String[0];
                result.add(new UcbResumeData.CourseData(
                        cells.get(0),
                        cells.get(1),
                        location.length > 0 ? emptyToNull(location[0]) : null,
                        location.length > 1 ? emptyToNull(location[1]) : null
                ));
                putConfidence(confidence, "courses." + index + ".title", base - 5, cells.get(0));
                putConfidence(confidence, "courses." + index + ".institution", base - 5, cells.get(1));
            }
            return result;
        }
        List<String> lines = linesBetween(text, "TITULO DEL CURSO", "PUBLICACION");
        List<UcbResumeData.CourseData> result = new ArrayList<>();
        for (String line : lines) {
            if (normalized(line).contains("INSTITUCION") || line.length() < 12) continue;
            List<String> cells = tableCells(line);
            if (cells.size() < 2) continue;
            int index = result.size();
            result.add(new UcbResumeData.CourseData(cells.get(0), cells.get(1), null, null));
            putConfidence(confidence, "courses." + index + ".title", base - 15, cells.get(0));
            putConfidence(confidence, "courses." + index + ".institution", base - 15, cells.get(1));
        }
        return result;
    }

    private List<UcbResumeData.TeachingExperienceData> parseUcbTeaching(
            String text,
            Map<String, Integer> confidence,
            int base
    ) {
        List<String> lines = linesBetween(text, "OCR MATERIAS DICTADAS UCB", "FIN OCR MATERIAS DICTADAS UCB");
        LocalDate teachingStart = yearAfterLabel(text, "OCR INICIO DOCENCIA GENERAL UCB");
        if (teachingStart == null) teachingStart = yearAfterLabel(text, "ANO EN QUE COMENZO A DAR CLASES");
        LocalDate ucbStart = yearAfterLabel(text, "OCR INICIO DOCENCIA INSTITUCION UCB");
        if (ucbStart == null) ucbStart = yearAfterLabel(text, "ANO EN QUE COMENZO A DAR CLASES EN LA UC");
        List<UcbResumeData.TeachingExperienceData> result = new ArrayList<>();
        List<Integer> unresolvedEndRows = new ArrayList<>();
        for (String line : lines) {
            List<String> cells = tableCells(line);
            if (cells.size() < 3) continue;
            String subject = nullIfOcrPlaceholder(cells.get(0));
            String university = nullIfOcrPlaceholder(cells.get(1));
            if (subject == null && university == null) continue;
            subject = closestKnownValue(subject, KNOWN_SUBJECTS, 0.50d);
            university = normalizeInstitutionName(university);
            List<LocalDate> startValues = monthYearsFromOcrCell(cells.get(2));
            List<LocalDate> endValues = cells.size() > 3 ? monthYearsFromOcrCell(cells.get(3)) : List.of();
            LocalDate startDate = startValues.isEmpty() ? recoverFiveDigitMonthYear(cells.get(2)) : startValues.get(0);
            LocalDate endDate = endValues.isEmpty() && cells.size() > 3
                    ? recoverFiveDigitMonthYear(cells.get(3))
                    : endValues.isEmpty() ? null : endValues.get(0);
            if (cells.size() > 3 && isAmbiguousDecemberCell(cells.get(3), endDate)) {
                int ambiguousYear = endDate.getYear();
                boolean decemberSeen = result.stream()
                        .map(UcbResumeData.TeachingExperienceData::endDate)
                        .anyMatch(date -> date != null && date.getYear() == ambiguousYear && date.getMonthValue() == 12);
                if (decemberSeen) endDate = LocalDate.of(ambiguousYear, 12, 1);
            }
            if (subject == null || university == null || startDate == null) continue;
            int index = result.size();
            result.add(new UcbResumeData.TeachingExperienceData(
                    teachingStart,
                    ucbStart,
                    subject,
                    university,
                    startDate,
                    endDate
            ));
            if (endDate == null && cells.size() > 3 && cells.get(3).replaceAll("\\D", "").length() >= 4) {
                unresolvedEndRows.add(index);
            }
            putConfidence(confidence, "teachingExperiences." + index + ".subject", base - 5, subject);
            putConfidence(confidence, "teachingExperiences." + index + ".university", base - 5, university);
            putConfidence(confidence, "teachingExperiences." + index + ".startDate", base - 15,
                    startDate);
        }
        LocalDate dominantEndDate = dominantTeachingEndDate(result);
        if (dominantEndDate != null) {
            for (int index : unresolvedEndRows) {
                UcbResumeData.TeachingExperienceData value = result.get(index);
                result.set(index, new UcbResumeData.TeachingExperienceData(
                        value.teachingStartDate(),
                        value.ucbTeachingStartDate(),
                        value.subject(),
                        value.university(),
                        value.startDate(),
                        dominantEndDate
                ));
            }
        }
        return result;
    }

    private LocalDate dominantTeachingEndDate(List<UcbResumeData.TeachingExperienceData> values) {
        Map<LocalDate, Integer> occurrences = new LinkedHashMap<>();
        for (UcbResumeData.TeachingExperienceData value : values) {
            if (value.endDate() != null) occurrences.merge(value.endDate(), 1, Integer::sum);
        }
        return occurrences.entrySet().stream()
                .filter(entry -> entry.getValue() >= 2)
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse(null);
    }

    private List<UcbResumeData.AuditActivityData> parseUcbAuditActivities(
            String text,
            Map<String, Integer> confidence,
            int base
    ) {
        List<String> lines = linesBetween(text, "ACTIVIDADES DE CONSULTORIA", "TIPO (1) CONS");
        List<UcbResumeData.AuditActivityData> result = new ArrayList<>();
        for (String line : lines) {
            List<LocalDate> dates = monthYears(line);
            if (dates.isEmpty()) continue;
            List<String> cells = tableCells(line);
            if (cells.size() < 3) continue;
            int typeIndex = -1;
            for (int i = 1; i < cells.size(); i++) {
                if (cells.get(i).trim().matches("[12iI]") ) {
                    typeIndex = i;
                    break;
                }
            }
            if (typeIndex < 2) continue;
            String title = cells.get(0);
            String organization = String.join(" ", cells.subList(1, typeIndex));
            if (title.length() < 8 || organization.length() < 3) continue;
            int index = result.size();
            String type = cells.get(typeIndex).trim().equals("2") ? "Investigación" : "Consultoría";
            LocalDate date = dates.get(dates.size() - 1);
            result.add(new UcbResumeData.AuditActivityData(type, title, organization, date));
            putConfidence(confidence, "auditActivities." + index + ".title", base - 10, title);
            putConfidence(confidence, "auditActivities." + index + ".organization", base - 10, organization);
            putConfidence(confidence, "auditActivities." + index + ".date", base - 5, date);
        }
        return result;
    }

    private List<UcbResumeData.DistinctionData> parseUcbDistinctions(
            String text,
            Map<String, Integer> confidence,
            int base
    ) {
        List<String> lines = linesBetween(text, "TIPO DE DISTINCION", "CLASE DE DISTINCION: MEDALLA");
        List<UcbResumeData.DistinctionData> result = new ArrayList<>();
        for (String line : lines) {
            List<LocalDate> dates = monthYears(line);
            if (dates.isEmpty()) continue;
            List<String> cells = tableCells(line);
            if (cells.size() < 4) continue;
            String type = cells.get(0).replaceFirst("^N(?=INSTITUCIONAL)", "");
            if (!normalized(type).matches(".*(INSTITUCIONAL|NACIONAL|INTERNACIONAL).*") ) continue;
            int index = result.size();
            LocalDate date = dates.get(dates.size() - 1);
            result.add(new UcbResumeData.DistinctionData(
                    type,
                    cells.get(1),
                    cells.get(2),
                    cells.size() > 4 ? cells.get(3) : null,
                    date
            ));
            putConfidence(confidence, "distinctions." + index + ".type", base - 10, type);
            putConfidence(confidence, "distinctions." + index + ".organization", base - 10, cells.get(2));
            putConfidence(confidence, "distinctions." + index + ".date", base - 5, date);
        }
        return result;
    }

    private List<UcbResumeData.AffiliationData> parseUcbAffiliations(
            String text,
            Map<String, Integer> confidence,
            int base
    ) {
        List<String> lines = linesBetween(text, "OCR AFILIACIONES UCB", "FIN OCR AFILIACIONES UCB");
        List<UcbResumeData.AffiliationData> result = new ArrayList<>();
        for (String line : lines) {
            List<String> cells = tableCells(line);
            if (cells.size() < 3) continue;
            String institution = nullIfOcrPlaceholder(cells.get(0));
            String condition = nullIfOcrPlaceholder(cells.get(1));
            if (institution == null && condition == null) continue;
            if (!credibleAffiliationValue(institution)) continue;
            List<LocalDate> dates = monthYearsFromOcrCell(cells.get(2));
            int index = result.size();
            result.add(new UcbResumeData.AffiliationData(
                    institution,
                    condition,
                    dates.isEmpty() ? null : dates.get(0)
            ));
            putConfidence(confidence, "affiliations." + index + ".institution", base - 5, institution);
            putConfidence(confidence, "affiliations." + index + ".condition", base - 5, condition);
        }
        String rawInstitution = cleanTableValue(previousLine(rawLines(text), "NOMBRE COMPLETO"));
        if (rawInstitution != null) rawInstitution = rawInstitution.replaceFirst("^[|\\]\\s]+", "").trim();
        if (credibleAffiliationValue(rawInstitution)) {
            String institution = extractKnownContainedValue(rawInstitution, KNOWN_AFFILIATIONS);
            if (institution == null) institution = rawInstitution;
            String condition = normalized(rawInstitution).contains("MIEMBRO")
                    ? "Miembro"
                    : result.isEmpty() ? null : result.get(0).condition();
            LocalDate date = result.isEmpty() ? null : result.get(0).date();
            result.clear();
            result.add(new UcbResumeData.AffiliationData(institution, condition, date));
            putConfidence(confidence, "affiliations.0.institution", base - 10, institution);
        }
        return result;
    }

    private boolean credibleAffiliationValue(String value) {
        if (value == null || value.length() < 6 || value.matches("(?i).*(.)\\1\\1.*")) return false;
        long letters = value.chars().filter(Character::isLetter).count();
        return letters >= 5 && value.trim().contains(" ");
    }

    private String nullIfOcrPlaceholder(String value) {
        return value == null || normalized(value).equals("NO_RECONOCIDO") ? null : value;
    }

    private List<UcbResumeData.WorkReferenceData> parseUcbReferences(
            String text,
            Map<String, Integer> confidence,
            int base
    ) {
        List<String> lines = linesBetween(text, "NOMBRE COMPLETO", "TIENE USTED PARIENTES");
        List<UcbResumeData.WorkReferenceData> result = new ArrayList<>();
        for (String line : lines) {
            List<String> cells = tableCells(line);
            if (cells.size() < 4) continue;
            String name = cells.get(0);
            if (normalized(name).contains("CARGO") || name.split("\\s+").length < 2) continue;
            String phone = firstMatch(PHONE, line);
            String email = firstMatch(EMAIL, line);
            if (email == null) email = repairOcrEmail(line);
            int index = result.size();
            result.add(new UcbResumeData.WorkReferenceData(
                    name,
                    cells.get(1),
                    cells.get(2),
                    cells.get(3),
                    phone,
                    email
            ));
            putConfidence(confidence, "workReferences." + index + ".fullName", base - 10, name);
            putConfidence(confidence, "workReferences." + index + ".position", base - 10, cells.get(1));
        }
        return result;
    }

    private UcbResumeData.Personal parsePersonal(
            String text,
            Map<String, Integer> confidence,
            int base,
            List<String> warnings
    ) {
        String names = labeled(text, "(?:nombres?|nombre\\s+completo)");
        String firstLastName = labeled(text, "(?:primer\\s+apellido|apellido\\s+paterno)");
        String secondLastName = labeled(text, "(?:segundo\\s+apellido|apellido\\s+materno)");
        String fullName = labeled(text, "nombre\\s+completo");
        if (fullName != null && (names == null || firstLastName == null)) {
            String[] parts = fullName.split("\\s+");
            if (parts.length >= 3) {
                if (names == null) names = String.join(" ", Arrays.copyOf(parts, parts.length - 2));
                if (firstLastName == null) firstLastName = parts[parts.length - 2];
                if (secondLastName == null) secondLastName = parts[parts.length - 1];
                putConfidence(confidence, "personal.names", base - 15, names);
                putConfidence(confidence, "personal.firstLastName", base - 15, firstLastName);
                putConfidence(confidence, "personal.secondLastName", base - 15, secondLastName);
            }
        }
        String documentNumber = labeled(text, "(?:c\\.?\\s*[il1]\\.?|cedula|cédula|documento|nro\\.?\\s*documento)");
        if (documentNumber != null) documentNumber = documentNumber.replaceAll("(?i)^(?:de\\s+identidad|n[°ºo]?)\\s*", "").trim();
        String documentType = documentNumber == null ? null : "CI";
        String email = firstMatch(EMAIL, text);
        String cellphone = firstMatch(PHONE, text);
        LocalDate birthdate = parseDate(labeled(text, "(?:fecha\\s+de\\s+nacimiento|nacimiento)"));
        String gender = labeled(text, "(?:genero|género|sexo)");
        String maritalStatus = labeled(text, "estado\\s+civil");
        String nationality = labeled(text, "nacionalidad");
        String address = labeled(text, "(?:direccion|dirección|domicilio)");
        String birthPlace = labeled(text, "lugar\\s+de\\s+nacimiento");
        String issuedIn = labeled(text, "(?:expedido\\s+en|lugar\\s+de\\s+expedicion|lugar\\s+de\\s+expedición)");

        putConfidence(confidence, "personal.names", base, names);
        putConfidence(confidence, "personal.firstLastName", base, firstLastName);
        putConfidence(confidence, "personal.secondLastName", base, secondLastName);
        putConfidence(confidence, "personal.documentNumber", base, documentNumber);
        putConfidence(confidence, "personal.documentType", base, documentType);
        putConfidence(confidence, "personal.birthdate", base, birthdate);
        putConfidence(confidence, "personal.email", base, email);
        putConfidence(confidence, "personal.cellphone", base - 5, cellphone);
        putConfidence(confidence, "personal.gender", base, gender);
        putConfidence(confidence, "personal.maritalStatus", base, maritalStatus);
        putConfidence(confidence, "personal.nationality", base, nationality);
        putConfidence(confidence, "personal.address", base, address);
        putConfidence(confidence, "personal.birthPlace", base, birthPlace);
        putConfidence(confidence, "personal.documentIssuedIn", base, issuedIn);

        if (documentNumber == null) warnings.add("No se reconoció el número de documento del candidato.");
        if (names == null || firstLastName == null) warnings.add("No se reconoció con suficiente claridad el nombre completo del candidato.");
        if (birthdate == null) warnings.add("No se reconoció la fecha de nacimiento del candidato.");
        return new UcbResumeData.Personal(
                firstLastName, secondLastName, names, null, documentType, documentNumber,
                issuedIn, gender, maritalStatus, birthdate, birthPlace, nationality,
                address, null, null, null, cellphone, email
        );
    }

    private List<UcbResumeData.AcademicGradeData> parseAcademic(String text, Map<String, Integer> confidence, int base) {
        List<String> lines = sectionLines(text, "FORMACION ACADEMICA|EDUCACION|ESTUDIOS", "IDIOMAS|EXPERIENCIA|CURSOS|PUBLICACIONES|DISTINCIONES|REFERENCIAS");
        List<UcbResumeData.AcademicGradeData> result = new ArrayList<>();
        for (List<String> block : blocks(lines)) {
            String joined = String.join(" ", block);
            String degree = findKeywordLine(block, "doctor|ph\\.?d|maestr|master|magister|licenci|ingenier|tecnico|técnico|diplom|especialidad|bachiller");
            if (degree == null) continue;
            String institution = block.stream().filter(line -> !line.equals(degree) && !containsDate(line)).findFirst().orElse("");
            LocalDate date = lastDate(joined);
            int index = result.size();
            result.add(new UcbResumeData.AcademicGradeData(degree, institution, academicGrade(degree), date));
            putConfidence(confidence, "academicGrades." + index + ".title", base - 5, degree);
            putConfidence(confidence, "academicGrades." + index + ".institution", base - 10, institution);
            putConfidence(confidence, "academicGrades." + index + ".date", base - 10, date);
        }
        return result;
    }

    private List<UcbResumeData.LanguageData> parseLanguages(String text, Map<String, Integer> confidence, int base) {
        List<String> lines = sectionLines(text, "IDIOMAS", "EXPERIENCIA|CURSOS|PUBLICACIONES|DISTINCIONES|REFERENCIAS");
        List<UcbResumeData.LanguageData> result = new ArrayList<>();
        Pattern language = Pattern.compile("(?i)\\b(español|castellano|inglés|ingles|francés|frances|portugués|portugues|alemán|aleman|quechua|aymara|italiano)\\b");
        for (String line : lines) {
            Matcher matcher = language.matcher(line);
            if (!matcher.find()) continue;
            String level = normalized(line).contains("AVANZ") ? "Avanzado" : normalized(line).contains("INTERMED") ? "Intermedio" : normalized(line).contains("BASIC") ? "Básico" : "No especificado";
            int index = result.size();
            String name = titleCase(matcher.group(1));
            result.add(new UcbResumeData.LanguageData(name, level, level, level));
            putConfidence(confidence, "languages." + index + ".name", base, name);
        }
        return result;
    }

    private List<UcbResumeData.ProfessionalExperienceData> parseProfessional(String text, Map<String, Integer> confidence, int base) {
        List<String> lines = sectionLines(text, "EXPERIENCIA (?:PROFESIONAL|LABORAL)|HISTORIAL LABORAL", "EXPERIENCIA DOCENTE|DOCENCIA|CURSOS|PUBLICACIONES|DISTINCIONES|REFERENCIAS");
        List<UcbResumeData.ProfessionalExperienceData> result = new ArrayList<>();
        for (List<String> block : blocks(lines)) {
            String joined = String.join(" ", block);
            Matcher range = YEAR_RANGE.matcher(joined);
            if (!range.find() || block.size() < 2) continue;
            LocalDate start = LocalDate.of(Integer.parseInt(range.group(1)), 1, 1);
            LocalDate end = range.group(2).matches("\\d{4}") ? LocalDate.of(Integer.parseInt(range.group(2)), 12, 1) : null;
            String workPlace = cleanDateText(block.get(0));
            String position = cleanDateText(block.get(1));
            if (workPlace.isBlank() || position.isBlank()) continue;
            int index = result.size();
            result.add(new UcbResumeData.ProfessionalExperienceData(start, workPlace, position, start, end));
            putConfidence(confidence, "professionalExperiences." + index + ".workPlace", base - 10, workPlace);
            putConfidence(confidence, "professionalExperiences." + index + ".position", base - 10, position);
            putConfidence(confidence, "professionalExperiences." + index + ".startDate", base, start);
        }
        return result;
    }

    private List<UcbResumeData.TeachingExperienceData> parseTeaching(String text, Map<String, Integer> confidence, int base) {
        List<String> lines = sectionLines(text, "EXPERIENCIA DOCENTE|DOCENCIA", "CURSOS|PUBLICACIONES|DISTINCIONES|REFERENCIAS");
        List<UcbResumeData.TeachingExperienceData> result = new ArrayList<>();
        for (List<String> block : blocks(lines)) {
            Matcher range = YEAR_RANGE.matcher(String.join(" ", block));
            if (!range.find() || block.size() < 2) continue;
            LocalDate start = LocalDate.of(Integer.parseInt(range.group(1)), 1, 1);
            LocalDate end = range.group(2).matches("\\d{4}") ? LocalDate.of(Integer.parseInt(range.group(2)), 12, 1) : null;
            String subject = cleanDateText(block.get(0));
            String university = cleanDateText(block.get(1));
            int index = result.size();
            result.add(new UcbResumeData.TeachingExperienceData(start, null, subject, university, start, end));
            putConfidence(confidence, "teachingExperiences." + index + ".subject", base - 10, subject);
            putConfidence(confidence, "teachingExperiences." + index + ".university", base - 10, university);
        }
        return result;
    }

    private List<UcbResumeData.CourseData> parseCourses(String text, Map<String, Integer> confidence, int base) {
        List<String> lines = sectionLines(text, "CURSOS|FORMACION COMPLEMENTARIA|CAPACITACION", "PUBLICACIONES|DISTINCIONES|REFERENCIAS|AFILIACIONES");
        List<UcbResumeData.CourseData> result = new ArrayList<>();
        for (List<String> block : blocks(lines)) {
            if (block.size() < 2) continue;
            String title = cleanDateText(block.get(0));
            String institution = cleanDateText(block.get(1));
            if (title.isBlank() || institution.isBlank()) continue;
            int index = result.size();
            result.add(new UcbResumeData.CourseData(title, institution, null, null));
            putConfidence(confidence, "courses." + index + ".title", base - 10, title);
            putConfidence(confidence, "courses." + index + ".institution", base - 10, institution);
        }
        return result;
    }

    private List<UcbResumeData.PublicationData> parsePublications(String text, Map<String, Integer> confidence, int base) {
        List<String> lines = sectionLines(text, "PUBLICACIONES", "DISTINCIONES|REFERENCIAS|AFILIACIONES");
        List<UcbResumeData.PublicationData> result = new ArrayList<>();
        for (String line : lines) {
            if (line.length() < 8) continue;
            LocalDate date = lastDate(line);
            int index = result.size();
            result.add(new UcbResumeData.PublicationData("Publicación", cleanDateText(line), null, date));
            putConfidence(confidence, "publications." + index + ".title", base - 10, line);
        }
        return result;
    }

    private List<UcbResumeData.DistinctionData> parseDistinctions(String text, Map<String, Integer> confidence, int base) {
        List<String> lines = sectionLines(text, "DISTINCIONES|RECONOCIMIENTOS|PREMIOS", "REFERENCIAS|AFILIACIONES");
        List<UcbResumeData.DistinctionData> result = new ArrayList<>();
        for (List<String> block : blocks(lines)) {
            if (block.size() < 2) continue;
            int index = result.size();
            result.add(new UcbResumeData.DistinctionData("Reconocimiento", "Institucional", block.get(1), null, lastDate(String.join(" ", block))));
            putConfidence(confidence, "distinctions." + index + ".organization", base - 10, block.get(1));
        }
        return result;
    }

    private List<UcbResumeData.WorkReferenceData> parseReferences(String text, Map<String, Integer> confidence, int base) {
        List<String> lines = sectionLines(text, "REFERENCIAS (?:LABORALES|PROFESIONALES)|REFERENCIAS", "FAMILIARES|DECLARACION|DECLARACIÓN");
        List<UcbResumeData.WorkReferenceData> result = new ArrayList<>();
        for (List<String> block : blocks(lines)) {
            if (block.size() < 2) continue;
            String joined = String.join(" ", block);
            String email = firstMatch(EMAIL, joined);
            String phone = firstMatch(PHONE, joined);
            int index = result.size();
            result.add(new UcbResumeData.WorkReferenceData(block.get(0), block.get(1), block.size() > 2 ? block.get(2) : null, null, phone, email));
            putConfidence(confidence, "workReferences." + index + ".fullName", base - 10, block.get(0));
        }
        return result;
    }

    private List<String> normalizeSections(List<String> requested) {
        if (requested == null || requested.isEmpty()) return ALL_SECTIONS;
        Set<String> allowed = new LinkedHashSet<>();
        for (String section : requested) {
            if (section != null && ALL_SECTIONS.contains(section.trim().toLowerCase(Locale.ROOT))) {
                allowed.add(section.trim().toLowerCase(Locale.ROOT));
            }
        }
        return allowed.isEmpty() ? ALL_SECTIONS : List.copyOf(allowed);
    }

    /**
     * Keeps the horizontal gaps produced by Tesseract because the institutional
     * form uses those gaps as table-column separators.
     */
    private List<String> rawLines(String text) {
        if (text == null || text.isBlank()) return List.of();
        return text.lines()
                .map(line -> line.replaceAll("^[ \\t]+|[ \\t]+$", ""))
                .filter(line -> !line.isBlank())
                .toList();
    }

    private String previousLine(List<String> lines, String marker) {
        String normalizedMarker = normalized(marker);
        for (int i = 0; i < lines.size(); i++) {
            if (!normalized(lines.get(i)).contains(normalizedMarker)) continue;
            for (int previous = i - 1; previous >= 0; previous--) {
                if (!lines.get(previous).isBlank()) return lines.get(previous);
            }
        }
        return null;
    }

    private int indexContaining(List<String> lines, String marker) {
        String normalizedMarker = normalized(marker);
        for (int index = 0; index < lines.size(); index++) {
            if (normalized(lines.get(index)).contains(normalizedMarker)) return index;
        }
        return -1;
    }

    private List<String> tableCells(String line) {
        if (line == null || line.isBlank()) return List.of();
        return Arrays.stream(line.replace('¦', '|').split("\\s*\\|\\s*|\\s{2,}"))
                .map(this::cleanTableValue)
                .filter(value -> value != null && !value.isBlank())
                .toList();
    }

    private List<String> linesBetween(String text, String start, String end) {
        List<String> lines = rawLines(text);
        String startMarker = normalized(start);
        String endMarker = normalized(end);
        int startIndex = -1;
        for (int i = 0; i < lines.size(); i++) {
            if (normalized(lines.get(i)).contains(startMarker)) {
                startIndex = i + 1;
                break;
            }
        }
        if (startIndex < 0) return List.of();
        int endIndex = lines.size();
        for (int i = startIndex; i < lines.size(); i++) {
            if (normalized(lines.get(i)).contains(endMarker)) {
                endIndex = i;
                break;
            }
        }
        return List.copyOf(lines.subList(startIndex, endIndex));
    }

    private String lastMatchingWord(String line, String expression) {
        if (line == null) return null;
        Matcher matcher = Pattern.compile("(?i)\\b(" + expression + ")\\b").matcher(line.replace('_', ' '));
        String result = null;
        while (matcher.find()) result = matcher.group(1);
        return result == null ? null : titleCase(result);
    }

    private String extractBirthPlace(String line, String nationality) {
        if (line == null || nationality == null) return null;
        int nationalityIndex = normalized(line).lastIndexOf(normalized(nationality));
        if (nationalityIndex <= 0) return null;
        String beforeNationality = line.substring(0, Math.min(nationalityIndex, line.length()));
        List<String> cells = tableCells(beforeNationality);
        if (cells.size() < 2) return null;
        String candidate = cells.get(cells.size() - 1);
        return candidate.matches(".*\\d.*") ? null : candidate;
    }

    private List<String> allMatches(Pattern pattern, String text) {
        if (text == null) return List.of();
        List<String> result = new ArrayList<>();
        Matcher matcher = pattern.matcher(text);
        while (matcher.find()) result.add(matcher.group().trim());
        return result;
    }

    private String repairOcrEmail(String value) {
        if (value == null) return null;
        String compact = value.replaceAll("[_\\s]", "")
                .replaceAll("(?i)[QO0]amail\\.?com", "@gmail.com")
                .replaceAll("(?i)(?<=\\w)[Q0](?=(?:gmail|hotmail|outlook))", "@")
                .replaceAll("(?i)@?amail", "@gmail")
                .replaceAll("(?i)(gmail|hotmail|outlook)com$", "$1.com");
        if (!compact.contains("@")) {
            compact = compact.replaceFirst("(?i)(gmail|hotmail|outlook)\\.com$", "@$1.com");
        }
        Matcher matcher = EMAIL.matcher(compact);
        return matcher.find() ? matcher.group().toLowerCase(Locale.ROOT) : null;
    }

    private String normalizeCandidateEmail(
            String email,
            String names,
            String firstLastName,
            String secondLastName
    ) {
        if (email == null || names == null || firstLastName == null) return email;
        int at = email.indexOf('@');
        if (at <= 0) return email;
        String local = email.substring(0, at).toLowerCase(Locale.ROOT);
        String domain = email.substring(at + 1).toLowerCase(Locale.ROOT);
        String firstSurname = normalizedKey(firstLastName);
        String secondSurname = normalizedKey(secondLastName);
        String secondPrefix = secondSurname.substring(0, Math.min(3, secondSurname.length()));
        String best = null;
        int bestDistance = Integer.MAX_VALUE;
        for (String name : names.split("\\s+")) {
            String key = normalizedKey(name);
            if (key.isBlank()) continue;
            String candidate = key.substring(0, 1) + firstSurname + secondPrefix;
            int distance = closestSubstringDistance(local, candidate);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = candidate;
            }
        }
        return best != null && bestDistance <= 2 ? best + "@" + domain : email.toLowerCase(Locale.ROOT);
    }

    private int closestSubstringDistance(String source, String expected) {
        if (source.length() <= expected.length()) return levenshtein(source, expected);
        int bestDistance = Integer.MAX_VALUE;
        for (int start = 0; start <= source.length() - expected.length(); start++) {
            String window = source.substring(start, start + expected.length());
            bestDistance = Math.min(bestDistance, levenshtein(window, expected));
        }
        return bestDistance;
    }

    private String digitsOnly(String value) {
        if (value == null) return null;
        String digits = value.replaceAll("\\D", "");
        return digits.length() >= 5 ? digits : null;
    }

    private String normalizeGender(String value) {
        if (value == null) return null;
        String key = normalizedKey(value);
        if (key.equals("f") || key.startsWith("femenin")) return "F";
        if (key.equals("m") || key.startsWith("masculin")) return "M";
        return null;
    }

    private String normalizeMaritalStatus(String value) {
        if (value == null) return null;
        String key = normalizedKey(value);
        if (key.startsWith("solter")) return "SOLTERO";
        if (key.startsWith("casad")) return "CASADO";
        if (key.startsWith("divorciad")) return "DIVORCIADO";
        if (key.startsWith("viud")) return "VIUDO";
        return null;
    }

    private String normalizeNationality(String value) {
        if (value == null) return null;
        String key = normalizedKey(value);
        if (key.startsWith("bolivian")) return "Boliviana";
        if (key.startsWith("argentin")) return "Argentina";
        if (key.startsWith("peruan")) return "Peruana";
        if (key.startsWith("chilen")) return "Chilena";
        if (key.startsWith("brasilen")) return "Brasileña";
        return null;
    }

    private String normalizeBirthPlace(String value) {
        if (value == null) return null;
        String key = normalizedKey(value);
        if (key.contains("lapaz")) return "La Paz";
        if (key.contains("santacruz")) return "Santa Cruz";
        if (key.contains("cochabamba")) return "Cochabamba";
        if (key.contains("tarija")) return "Tarija";
        if (key.contains("sucre")) return "Sucre";
        if (key.contains("oruro")) return "Oruro";
        if (key.contains("potosi")) return "Potosí";
        if (key.contains("trinidad")) return "Trinidad";
        if (key.contains("cobija")) return "Cobija";
        return null;
    }

    private String normalizePensionFund(String value) {
        if (value == null) return null;
        String key = normalizedKey(value);
        if (key.contains("futuro") && key.contains("boliv")) return "Futuro de Bolivia";
        if (key.contains("prevision") && key.contains("boliv")) return "Previsión BBVA";
        return cleanValue(value);
    }

    private AddressParts splitAddressAndZone(String value) {
        String cleaned = cleanValue(value);
        if (cleaned == null) return new AddressParts(null, null);
        cleaned = cleaned.replaceAll("(?i)N\\s*[*º°]?\\s*(?=\\d)", "N°");
        cleaned = cleaned.replaceAll("(?i)\\bBa[iyj]lo\\b", "Bajo")
                .replaceAll("(?i)\\bSe[a-záéíóúñ]{3,}ncoma\\b", "Seguencoma");
        int separator = cleaned.indexOf(',');
        if (separator > 0 && separator < cleaned.length() - 1) {
            return new AddressParts(
                    cleaned.substring(0, separator).trim(),
                    cleaned.substring(separator + 1).trim()
            );
        }
        Matcher zoneMarker = Pattern.compile("(?i)\\b(Bajo|Alto)\\s+.+$").matcher(cleaned);
        if (zoneMarker.find() && zoneMarker.start() > 0) {
            return new AddressParts(
                    cleaned.substring(0, zoneMarker.start()).replaceAll("[,.]+$", "").trim(),
                    zoneMarker.group().trim()
            );
        }
        return new AddressParts(cleaned, null);
    }

    private String normalizedKey(String value) {
        if (value == null) return "";
        return Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .replaceAll("[^A-Za-z0-9]", "")
                .toLowerCase(Locale.ROOT);
    }

    private String emptyToNull(String value) {
        String cleaned = cleanTableValue(value);
        return cleaned == null || cleaned.isBlank() ? null : cleaned;
    }

    private AcademicColumns academicColumns(String line) {
        if (line == null) return new AcademicColumns(null, null, null);
        line = line.replaceAll(
                "(?i)(?<=\\d)(?=(Universidad|Centro|Colegio|Calegio|Escuela|Instituto|Academia|HAPRIG))",
                " "
        );
        Matcher gradeMatcher = Pattern.compile(
                "(?i)\\b(T[eé]cnico(?:\\s+Superior)?|Secundari[oa]|Secundañ[oa]|Licenciatura|Certificado|Diplomado|Maestr[ií]a|Doctorado)\\b"
        ).matcher(line);
        String grade = null;
        int gradeStart = line.length();
        while (gradeMatcher.find()) {
            grade = gradeMatcher.group(1);
            gradeStart = gradeMatcher.start();
        }
        String prefix = line.substring(0, gradeStart).replace('|', ' ').trim();
        Matcher institutionMatcher = Pattern.compile(
                "(?i)\\b(Universidad|Centro|Colegio|Calegio|Escuela|Instituto|Academia|HAPRIG)\\b"
        ).matcher(prefix);
        if (!institutionMatcher.find()) return new AcademicColumns(prefix, null, grade);
        return new AcademicColumns(
                prefix.substring(0, institutionMatcher.start()).trim(),
                prefix.substring(institutionMatcher.start()).trim(),
                grade
        );
    }

    private String cleanTableValue(String value) {
        if (value == null) return null;
        String result = value
                .replaceAll("^[\\s:;|._\\-\\[\\]]+|[\\s:;|._\\-\\[\\]]+$", "")
                .replaceAll("\\s+", " ")
                .trim();
        return result.isBlank() ? null : result;
    }

    private String normalizeAcademicTitle(String value) {
        String cleaned = cleanTableValue(value);
        if (cleaned == null) return null;
        cleaned = cleaned
                .replaceAll("(?i)\\bBachiler\\b", "Bachiller")
                .replaceAll("(?i)\\bEducacion\\b", "Educación")
                .replaceAll("(?i)\\bMaestria\\b", "Maestría")
                .replaceAll("(?i)\\s+[7|]+$", "")
                .replaceAll("[\\[\\]¡!]+$", "")
                .replaceAll("\\s+", " ")
                .trim();
        return cleaned.isBlank() ? null : closestKnownValue(cleaned, KNOWN_ACADEMIC_TITLES, 0.56d);
    }

    private String normalizeInstitutionName(String value) {
        String cleaned = cleanTableValue(value);
        if (cleaned == null) return null;
        String key = normalized(cleaned).replaceAll("[^A-Z0-9]+", " ");
        if (key.matches(".*(?:SALES|SALEZ|SAULES|SALESA).*(?:BOL|BOLA|LICLMMA).*")) {
            return "Universidad Salesiana de Bolivia";
        }
        if (key.matches(".*(?:CATOL|CAVLIC|LAVLIC|CASLIC|CALLIC|PABLO|PAIBLO|PALBLO).*")) {
            return "Universidad Católica Boliviana San Pablo";
        }
        return closestKnownValue(cleaned, KNOWN_INSTITUTIONS, 0.50d);
    }

    private String normalizeAcademicGrade(String value) {
        String cleaned = cleanTableValue(value);
        return closestKnownValue(cleaned, KNOWN_ACADEMIC_GRADES, 0.74d);
    }

    private String closestKnownValue(String value, List<String> knownValues, double minimumSimilarity) {
        if (value == null || value.isBlank()) return null;
        String source = normalized(value).replaceAll("[^A-Z0-9]+", " ").trim();
        String best = value;
        double bestSimilarity = 0d;
        for (String known : knownValues) {
            String target = normalized(known).replaceAll("[^A-Z0-9]+", " ").trim();
            double lengthRatio = (double) Math.min(source.length(), target.length())
                    / Math.max(1, Math.max(source.length(), target.length()));
            if (lengthRatio >= 0.78d && (source.contains(target) || target.contains(source))) return known;
            int distance = levenshtein(source, target);
            double similarity = 1d - (double) distance / Math.max(1, Math.max(source.length(), target.length()));
            if (similarity > bestSimilarity) {
                bestSimilarity = similarity;
                best = known;
            }
        }
        return bestSimilarity >= minimumSimilarity ? best : value;
    }

    private String extractKnownContainedValue(String value, List<String> knownValues) {
        if (value == null) return null;
        String source = normalized(value).replaceAll("[^A-Z0-9]+", " ").trim();
        for (String known : knownValues) {
            String target = normalized(known).replaceAll("[^A-Z0-9]+", " ").trim();
            if (source.contains(target)) return known;
        }
        return null;
    }

    private int levenshtein(String left, String right) {
        int[] previous = new int[right.length() + 1];
        int[] current = new int[right.length() + 1];
        for (int column = 0; column <= right.length(); column++) previous[column] = column;
        for (int row = 1; row <= left.length(); row++) {
            current[0] = row;
            for (int column = 1; column <= right.length(); column++) {
                int replacement = previous[column - 1]
                        + (left.charAt(row - 1) == right.charAt(column - 1) ? 0 : 1);
                current[column] = Math.min(
                        Math.min(previous[column] + 1, current[column - 1] + 1),
                        replacement
                );
            }
            int[] swap = previous;
            previous = current;
            current = swap;
        }
        return previous[right.length()];
    }

    private List<UcbResumeData.AcademicGradeData> deduplicateAcademic(
            List<UcbResumeData.AcademicGradeData> records
    ) {
        Map<String, UcbResumeData.AcademicGradeData> unique = new LinkedHashMap<>();
        for (UcbResumeData.AcademicGradeData record : records) {
            String key = normalized(record.title()) + "|" + normalized(record.institution());
            unique.putIfAbsent(key, record);
        }
        return List.copyOf(unique.values());
    }

    private LocalDate firstMonthYear(List<String> lines) {
        for (String line : lines) {
            List<LocalDate> dates = monthYears(line);
            if (!dates.isEmpty()) return dates.get(0);
        }
        return null;
    }

    private LocalDate yearAfterLabel(String text, String label) {
        List<String> lines = rawLines(text);
        String marker = normalized(label);
        for (int i = 0; i < lines.size(); i++) {
            if (!normalized(lines.get(i)).contains(marker)) continue;
            for (int offset = 0; offset <= 1 && i + offset < lines.size(); offset++) {
                Matcher year = Pattern.compile("(?<!\\d)((?:19|20)\\d{2})(?!\\d)").matcher(lines.get(i + offset));
                if (year.find()) {
                    int numericYear = Integer.parseInt(year.group(1));
                    if (numericYear >= 1950 && numericYear <= LocalDate.now().getYear() + 1) {
                        return LocalDate.of(numericYear, 1, 1);
                    }
                }
            }
        }
        return null;
    }

    private List<LocalDate> monthYears(String value) {
        if (value == null) return List.of();
        value = value
                .replaceAll("(?i)(?<![A-Z])D[E6][/.]((?:19|20)\\d{2})(?!\\d)", "06/$1")
                .replaceAll("(?i)(?<=\\d)[OQ](?=\\d)", "0");
        List<LocalDate> result = new ArrayList<>();
        Matcher separated = Pattern.compile(
                "(?<!\\d)(0?[1-9]|1[0-2])\\s*[/.-]\\s*((?:19|20)\\d{2})(?!\\d)"
        ).matcher(value);
        while (separated.find()) {
            result.add(LocalDate.of(Integer.parseInt(separated.group(2)), Integer.parseInt(separated.group(1)), 1));
        }
        if (!result.isEmpty()) return result;

        // A slash or the first digit of the year is often lost in tiny date cells: 02019 -> 02/2019.
        Matcher shortened = Pattern.compile("(?<!\\d)(0[1-9]|1[0-2])0(\\d{2})(?!\\d)").matcher(value);
        while (shortened.find()) {
            result.add(LocalDate.of(2000 + Integer.parseInt(shortened.group(2)), Integer.parseInt(shortened.group(1)), 1));
        }
        if (!result.isEmpty()) return result;

        // Tesseract sometimes removes the slash and prefixes a table-border digit: 1032019 -> 03/2019.
        Matcher compact = Pattern.compile("(?<!\\d)\\d?(0[1-9]|1[0-2])((?:19|20)\\d{2})(?!\\d)").matcher(value);
        while (compact.find()) {
            result.add(LocalDate.of(Integer.parseInt(compact.group(2)), Integer.parseInt(compact.group(1)), 1));
        }
        return result;
    }

    private List<LocalDate> monthYearsFromOcrCell(String value) {
        if (value == null) return List.of();
        String repaired = value.toUpperCase(Locale.ROOT)
                .replace('O', '0')
                .replace('Q', '0')
                .replace('D', '0')
                .replace('B', '8')
                .replace('Z', '2')
                .replace('F', '/')
                .replaceAll("(?<=\\d)\\s+(?=\\d)", "");
        return monthYears(repaired).stream()
                .map(this::repairImplausibleOcrYear)
                .toList();
    }

    private LocalDate recoverFiveDigitMonthYear(String value) {
        if (value == null) return null;
        String digits = value.replaceAll("\\D", "");
        Matcher matcher = Pattern.compile("^([1-9])((?:19|20)\\d{2})$").matcher(digits);
        if (!matcher.matches()) return null;
        return LocalDate.of(Integer.parseInt(matcher.group(2)), Integer.parseInt(matcher.group(1)), 1);
    }

    private boolean isAmbiguousDecemberCell(String value, LocalDate parsed) {
        if (value == null || parsed == null || parsed.getMonthValue() != 2) return false;
        return value.replaceAll("\\D", "").matches("2(?:19|20)\\d{2}");
    }

    private LocalDate repairImplausibleOcrYear(LocalDate value) {
        int currentYear = LocalDate.now().getYear();
        int year = value.getYear();
        // In these narrow UCB date cells, the second digit of 202x is commonly
        // read as 7 (2073 instead of 2023). Only repair clearly impossible
        // experience dates; legitimate past dates remain untouched.
        if (year > currentYear + 1 && year >= 2070 && year <= 2079) {
            return value.withYear(year - 50);
        }
        return value;
    }

    private ExperienceColumns experienceColumns(String line) {
        if (line == null) return new ExperienceColumns(null, null);
        Matcher position = Pattern.compile(
                "(?i)\\b(Docente|Auditor|Encargad[oa]|Staff|Ingenier[oa]|Consultor[oa]|Analista|Responsable|Jefe|Director[oa]?|Gerente|Administrador[oa]?)\\b"
        ).matcher(line);
        if (!position.find() || position.start() == 0) return new ExperienceColumns(null, null);
        return new ExperienceColumns(
                line.substring(0, position.start()).replaceAll("[\\]\\[]+$", "").trim(),
                line.substring(position.start()).trim()
        );
    }

    private List<UcbResumeData.ProfessionalExperienceData> deduplicateProfessional(
            List<UcbResumeData.ProfessionalExperienceData> records
    ) {
        Map<String, UcbResumeData.ProfessionalExperienceData> unique = new LinkedHashMap<>();
        for (UcbResumeData.ProfessionalExperienceData record : records) {
            String key = normalized(record.workPlace()) + "|" + normalized(record.position()) + "|" + record.startDate();
            unique.putIfAbsent(key, record);
        }
        return List.copyOf(unique.values());
    }

    private record AcademicColumns(String title, String institution, String grade) {
    }

    private record ExperienceColumns(String workPlace, String position) {
    }

    private record AddressParts(String address, String zone) {
    }

    private String labeled(String text, String labelPattern) {
        Pattern pattern = Pattern.compile("(?im)^\\s*(?:" + labelPattern + ")\\s*[:.-]?\\s*([^\\n|]{2,100})$");
        Matcher matcher = pattern.matcher(text);
        return matcher.find() ? cleanValue(matcher.group(1)) : null;
    }

    private List<String> sectionLines(String text, String start, String end) {
        String plain = normalized(text);
        Pattern startPattern = Pattern.compile("(?m)^.*(?:" + start + ").*$");
        Matcher startMatcher = startPattern.matcher(plain);
        if (!startMatcher.find()) return List.of();
        String tail = plain.substring(startMatcher.end());
        Matcher endMatcher = Pattern.compile("(?m)^.*(?:" + end + ").*$").matcher(tail);
        if (endMatcher.find()) tail = tail.substring(0, endMatcher.start());
        return tail.lines()
                .map(this::cleanValue)
                .filter(line -> line != null && line.length() >= 2)
                .limit(100)
                .toList();
    }

    private List<List<String>> blocks(List<String> lines) {
        List<List<String>> result = new ArrayList<>();
        List<String> current = new ArrayList<>();
        for (String line : lines) {
            if (current.size() >= 4) {
                result.add(List.copyOf(current));
                current.clear();
            }
            current.add(line);
            if (containsDate(line) && current.size() >= 2) {
                result.add(List.copyOf(current));
                current.clear();
            }
        }
        if (!current.isEmpty()) result.add(List.copyOf(current));
        return result;
    }

    private String findKeywordLine(List<String> lines, String keywords) {
        Pattern pattern = Pattern.compile("(?i).*\\b(?:" + keywords + ").*");
        return lines.stream().filter(line -> pattern.matcher(line).matches()).findFirst().orElse(null);
    }

    private String academicGrade(String title) {
        String value = normalized(title);
        if (value.contains("DOCTOR") || value.contains("PH.D")) return "Doctorado";
        if (value.contains("MAESTR") || value.contains("MASTER") || value.contains("MAGISTER")) return "Maestría";
        if (value.contains("DIPLOM")) return "Diplomado";
        if (value.contains("LICENCI") || value.contains("INGENIER")) return "Licenciatura";
        return "Otro";
    }

    private String firstMatch(Pattern pattern, String text) {
        Matcher matcher = pattern.matcher(text);
        return matcher.find() ? matcher.group().trim() : null;
    }

    private LocalDate parseDate(String value) {
        if (value == null) return null;
        Matcher matcher = DATE.matcher(value);
        if (matcher.find()) {
            try {
                return LocalDate.of(
                        Integer.parseInt(matcher.group(3)),
                        Integer.parseInt(matcher.group(2)),
                        Integer.parseInt(matcher.group(1))
                );
            } catch (DateTimeException ignored) {
                return null;
            }
        }
        for (DateTimeFormatter formatter : List.of(
                DateTimeFormatter.ofPattern("d MMMM uuuu", new Locale("es")),
                DateTimeFormatter.ISO_LOCAL_DATE
        )) {
            try {
                return LocalDate.parse(value.trim().toLowerCase(new Locale("es")), formatter);
            } catch (DateTimeParseException ignored) {
                // Try the next accepted format.
            }
        }
        Matcher year = Pattern.compile("(?<!\\d)(19|20)\\d{2}(?!\\d)").matcher(value);
        return year.find() ? LocalDate.of(Integer.parseInt(year.group()), 1, 1) : null;
    }

    private LocalDate parseCompactOcrDate(String value) {
        if (value == null) return null;
        String digits = value.replaceAll("\\D", "");
        if (digits.length() != 6 && digits.length() != 8) return null;
        try {
            int day = Integer.parseInt(digits.substring(0, 2));
            int month = Integer.parseInt(digits.substring(2, 4));
            int year;
            if (digits.length() == 8) {
                year = Integer.parseInt(digits.substring(4));
            } else {
                int shortYear = Integer.parseInt(digits.substring(4));
                int current = LocalDate.now().getYear() % 100;
                year = shortYear <= current ? 2000 + shortYear : 1900 + shortYear;
            }
            return LocalDate.of(year, month, day);
        } catch (DateTimeException | NumberFormatException ignored) {
            return null;
        }
    }

    private LocalDate lastDate(String value) {
        Matcher matcher = DATE.matcher(value);
        LocalDate result = null;
        while (matcher.find()) result = parseDate(matcher.group());
        if (result != null) return result;
        Matcher year = Pattern.compile("(?<!\\d)((?:19|20)\\d{2})(?!\\d)").matcher(value);
        while (year.find()) result = LocalDate.of(Integer.parseInt(year.group(1)), 1, 1);
        return result;
    }

    private boolean containsDate(String value) {
        return DATE.matcher(value).find() || YEAR_RANGE.matcher(value).find() || Pattern.compile("(?<!\\d)(?:19|20)\\d{2}(?!\\d)").matcher(value).find();
    }

    private String cleanDateText(String value) {
        String cleaned = cleanValue(value.replaceAll("(?i)\\b(?:19|20)\\d{2}\\s*(?:-|–|—|a|hasta)\\s*(?:actual(?:idad)?|presente|(?:19|20)\\d{2})\\b", ""));
        return cleaned == null ? "" : cleaned;
    }

    private String cleanValue(String value) {
        if (value == null) return null;
        String result = value.replaceAll("^[\\s:;|._-]+|[\\s|]+$", "").replaceAll("\\s+", " ").trim();
        return result.isBlank() ? null : result;
    }

    private String normalized(String value) {
        return Normalizer.normalize(value == null ? "" : value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toUpperCase(Locale.ROOT);
    }

    private String titleCase(String value) {
        String lower = value.toLowerCase(new Locale("es"));
        return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
    }

    private void putConfidence(Map<String, Integer> values, String field, int confidence, Object value) {
        if (value != null && !value.toString().isBlank()) values.put(field, Math.max(0, Math.min(100, confidence)));
    }

    public record Parsed(
            UcbResumeData data,
            Map<String, Integer> fieldConfidences,
            List<String> selectedSections
    ) {
    }
}
