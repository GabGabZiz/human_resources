package bo.ucb.rrhh.reclutamiento.candidate.application;

import org.apache.pdfbox.contentstream.PDFGraphicsStreamEngine;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.graphics.image.PDImage;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.pdfbox.text.TextPosition;

import java.awt.geom.Point2D;
import java.io.IOException;
import java.text.Normalizer;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.Year;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Parser for the UCB V.24 resume template.
 *
 * <p>Unlike V.23, V.24 lets tables grow and move the following sections to a
 * different page. The parser therefore works with section headings and a
 * virtual continuous document instead of assuming a fixed page for every
 * table.</p>
 */
final class UcbResumeV24PdfParser {

    // Letter pages are 792 points high. A small separation keeps independent
    // pages ordered while still allowing a table row split by Word to be
    // reconstructed across a page break.
    private static final float PAGE_OFFSET = 800f;
    private static final Pattern NUMERIC_MONTH_YEAR = Pattern.compile("(0?[1-9]|1[0-2])\\s*/\\s*((?:19|20)\\d{2}|\\d{2})");
    private static final Pattern YEAR = Pattern.compile("(?:19|20)\\d{2}");
    private static final Pattern EMAIL = Pattern.compile("[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}", Pattern.CASE_INSENSITIVE);
    private static final Map<String, Integer> MONTHS = months();

    UcbResumeData parse(PDDocument document) throws IOException {
        if (document.getNumberOfPages() < 4) {
            throw new InvalidUcbResumeFormatException(
                    "El formato UCB V.24 debe contener al menos cuatro páginas del formulario"
            );
        }

        List<PageText> pages = new ArrayList<>();
        for (int page = 1; page <= document.getNumberOfPages(); page++) {
            pages.add(PageText.read(document, page));
        }
        DocumentText text = new DocumentText(pages);
        validateTemplate(text);

        List<String> warnings = new ArrayList<>();
        if (pages.stream().anyMatch(page -> page.allText().contains("\uFFFD"))) {
            warnings.add(
                    "El PDF V.24 contiene caracteres cuya fuente no permite interpretarlos con exactitud; "
                            + "revisa los textos que incluyen el símbolo de reemplazo."
            );
        }

        Section academic = text.section("GRADO(S) ACADEMICO", "CONOCIMIENTOS DE OTROS IDIOMAS");
        Section languages = text.section("CONOCIMIENTOS DE OTROS IDIOMAS", "DATOS PROFESIONALES ACTUALES");
        Section currentJob = text.section("DATOS PROFESIONALES ACTUALES", "EXPERIENCIA PROFESIONAL");
        Section professional = text.section("EXPERIENCIA PROFESIONAL", "EXPERIENCIA DOCENTE");
        Section teaching = text.section("EXPERIENCIA DOCENTE", "CURSOS Y SEMINARIOS IMPARTIDOS");
        Section courses = text.section("CURSOS Y SEMINARIOS IMPARTIDOS", "PUBLICACIONES");
        Section publications = text.section("PUBLICACIONES", "ACTIVIDADES DE CONSULTORIA");
        Section audit = text.section("ACTIVIDADES DE CONSULTORIA", "PREMIOS Y DISTINCIONES");
        Section distinctions = text.section("PREMIOS Y DISTINCIONES", "AFILIACION EN INSTITUCIONES");
        Section affiliations = text.section("AFILIACION EN INSTITUCIONES", "REFERENCIAS LABORALES");
        Section references = text.section("REFERENCIAS LABORALES", "DECLARACION JURADA");
        Section relatives = text.sectionToEnd("DECLARACION JURADA");

        return new UcbResumeData(
                parsePersonal(pages.get(0), warnings),
                parseAcademicGrades(text, academic, warnings),
                parseLanguages(text, languages),
                parseCurrentJob(text, currentJob, warnings),
                parseProfessionalExperiences(text, professional),
                parseTeachingExperiences(text, teaching),
                parseCourses(text, courses),
                parsePublications(text, publications),
                parseAuditActivities(text, audit),
                parseDistinctions(text, distinctions),
                parseAffiliations(text, affiliations),
                parseWorkReferences(text, references),
                parseRelatives(text, relatives),
                List.copyOf(warnings)
        );
    }

    private void validateTemplate(DocumentText text) {
        String normalized = normalize(text.allText());
        if (!normalized.contains("(V.24)")
                || !normalized.contains("DATOS PERSONALES")
                || !normalized.contains("FORMACION ACADEMICA")
                || !normalized.contains("EXPERIENCIA PROFESIONAL")
                || !normalized.contains("REFERENCIAS LABORALES")) {
            throw new InvalidUcbResumeFormatException(
                    "El PDF no corresponde al formato UCB V.24 o no contiene texto seleccionable"
            );
        }
    }

    private UcbResumeData.Personal parsePersonal(PageText page, List<String> warnings) {
        String firstLastName = page.text(70, 174, 180, 205);
        String secondLastName = page.text(180, 174, 290, 205);
        String names = page.text(290, 172, 395, 205);
        String marriedLastName = page.text(395, 174, 535, 205);
        String documentNumber = digits(page.text(70, 220, 185, 249));
        String documentIssuedIn = page.text(185, 220, 315, 249);

        float documentX = page.xOf("X", 220, 249).orElse(338f);
        String documentType = documentX < 365 ? "CI" : documentX < 425 ? "CI_EXTRANJERO" : documentX < 480 ? "RUN" : "PASAPORTE";

        List<Float> marks = page.xValuesOf("X", 266, 296);
        String gender = marks.stream().filter(x -> x < 205).findFirst()
                .map(x -> x < 153 ? "M" : "F").orElse(null);
        String maritalStatus = marks.stream().filter(x -> x >= 205).findFirst()
                .map(x -> x < 315 ? "SOLTERO" : x < 390 ? "CASADO" : x < 465 ? "DIVORCIADO" : "VIUDO")
                .orElse(null);

        LocalDate birthdate = parseCompactDate(page.text(70, 308, 210, 337)).orElse(null);
        if (birthdate == null) warnings.add("No se pudo interpretar la fecha de nacimiento del formato V.24.");

        String birthPlace = page.text(210, 308, 375, 337);
        String nationality = page.text(375, 308, 535, 337);
        float addressLabelY = page.yOf("DIRECCION DOMICILIO", 330, 405).orElse(384f);
        String address = page.text(70, addressLabelY - 22, 360, addressLabelY - 2);
        // V.24 draws address and zone on the same uninterrupted line. Long
        // addresses can legitimately cross the visual zone boundary, so it is
        // safer to preserve the complete address than to invent a zone value.
        String zone = null;
        float pensionLabelY = page.yOf("GESTORA", 330, 405).orElse(384f);
        String pensionFund = page.text(365, pensionLabelY - 22, 535, pensionLabelY - 2);
        float homePhoneLabelY = page.yOf("TELEFONO DOMICILIO", 370, 440).orElse(425f);
        float mobileLabelY = page.yOf("TELEFONO MOVIL", 370, 440).orElse(425f);
        float emailLabelY = page.yOf("CORREO ELECTRONICO", 370, 440).orElse(425f);
        String homeTelephone = digits(page.text(70, homePhoneLabelY - 22, 205, homePhoneLabelY - 2));
        String cellphone = digits(page.text(205, mobileLabelY - 22, 350, mobileLabelY - 2));
        String email = firstEmail(page.text(345, emailLabelY - 22, 545, emailLabelY - 2));

        if (firstLastName.isBlank() || names.isBlank() || documentNumber.isBlank()) {
            throw new InvalidUcbResumeFormatException(
                    "No se pudieron identificar el nombre y el documento en la sección de datos personales V.24"
            );
        }
        return new UcbResumeData.Personal(
                firstLastName, emptyToNull(secondLastName), names, emptyToNull(marriedLastName),
                documentType, documentNumber, emptyToNull(documentIssuedIn), gender, maritalStatus,
                birthdate, emptyToNull(birthPlace), emptyToNull(nationality), emptyToNull(address),
                emptyToNull(zone), emptyToNull(pensionFund), emptyToNull(homeTelephone),
                emptyToNull(cellphone), emptyToNull(email)
        );
    }

    private List<UcbResumeData.AcademicGradeData> parseAcademicGrades(
            DocumentText text,
            Section section,
            List<String> warnings
    ) {
        float dataStart = text.yOf("UNIVERSIDAD/CENTRO/INSTITUTO", section).orElse(section.from()) + 5;
        List<Float> starts = dateRowStarts(text, 460, 550, dataStart, section.to(), true, true);
        List<Float> tableColumns = text.columns(dataStart, section.to(), 4).orElse(List.of());
        List<UcbResumeData.AcademicGradeData> result = new ArrayList<>();
        for (int index = 0; index < starts.size(); index++) {
            RowBounds row = rowBounds(text, starts, index, dataStart, section.to(), 90);
            List<Float> columns = text.columns(row, 4).orElse(tableColumns);
            float from = row.from();
            float to = row.to();
            Optional<LocalDate> date = parseMonthYear(cellText(text, row, columns, 3, 460, 550));
            if (date.isEmpty()) {
                warnings.add("Se omitió un grado académico V.24 sin fecha de titulación interpretable.");
                continue;
            }
            String title = cellText(text, row, columns, 0, 90, 235).replace("**", "").trim();
            String institution = cellText(text, row, columns, 1, 235, 400);
            String grade = cellText(text, row, columns, 2, 400, 460);
            if (!title.isBlank() && !institution.isBlank() && !grade.isBlank()) {
                result.add(new UcbResumeData.AcademicGradeData(title, institution, grade, date.get()));
            }
        }
        return result;
    }

    private List<UcbResumeData.LanguageData> parseLanguages(DocumentText text, Section section) {
        float dataStart = text.yOf("IDIOMA (ESPECIFICAR)", section).orElse(section.from()) + 15;
        List<UcbResumeData.LanguageData> result = new ArrayList<>();
        for (Line line : text.lines(90, dataStart, 205, section.to())) {
            String name = line.text().trim();
            if (name.isBlank() || normalize(name).contains("IDIOMA")) continue;
            result.add(new UcbResumeData.LanguageData(
                    name,
                    languageLevel(text, 205, 305, line.y()),
                    languageLevel(text, 305, 405, line.y()),
                    languageLevel(text, 405, 530, line.y())
            ));
        }
        return result;
    }

    private String languageLevel(DocumentText text, float fromX, float toX, float y) {
        Optional<Float> mark = text.xOf("X", fromX, y - 4, toX, y + 6);
        if (mark.isEmpty()) return "NO_ESPECIFICADO";
        float relative = (mark.get() - fromX) / (toX - fromX);
        return relative < 0.34 ? "AVANZADO" : relative < 0.67 ? "MEDIO" : "BASICO";
    }

    private UcbResumeData.CurrentJobData parseCurrentJob(
            DocumentText text,
            Section section,
            List<String> warnings
    ) {
        float employerLabelY = text.yOf("NOMBRE DE LA ENTIDAD DONDE TRABAJA", section)
                .orElse(section.from() + 50);
        float addressLabelY = text.yOf("DIRECCION DEL TRABAJO", section).orElse(section.from() + 90);
        float valueTop = Math.max(section.from() + 8f, employerLabelY - 55f);
        String employer = text.text(60, valueTop, 270, employerLabelY - 2);
        String position = text.text(270, valueTop, 410, employerLabelY - 2);
        String phone = emptyToNull(digits(text.text(405, valueTop, 550, employerLabelY - 2)));
        String address = emptyToNull(text.text(60, employerLabelY + 1, 350, addressLabelY - 2));
        LocalDate date = parseCompactDate(text.text(350, employerLabelY, 550, addressLabelY + 5)).orElse(null);
        if (employer.isBlank() && position.isBlank() && phone == null && address == null && date == null) return null;
        if (employer.isBlank()) warnings.add("Revisa el trabajo actual V.24: no se pudo interpretar la entidad empleadora.");
        if (position.isBlank()) warnings.add("Revisa el trabajo actual V.24: no se pudo interpretar la ocupación o cargo.");
        if (date == null) warnings.add("Revisa el trabajo actual V.24: no se pudo interpretar la fecha de incorporación.");
        return new UcbResumeData.CurrentJobData(
                emptyToNull(employer),
                emptyToNull(position),
                phone,
                address,
                date
        );
    }

    private List<UcbResumeData.ProfessionalExperienceData> parseProfessionalExperiences(
            DocumentText text,
            Section section
    ) {
        LocalDate professionalStart = parseYear(text.text(60, section.from(), 350, section.from() + 65))
                .map(year -> LocalDate.of(year, 1, 1)).orElse(null);
        float dataStart = text.yOf("LUGAR DE TRABAJO", section).orElse(section.from()) + 35;
        List<Float> starts = dateRowStarts(text, 440, 500, dataStart, section.to(), false, true);
        List<Float> tableColumns = text.columns(dataStart, section.to(), 4).orElse(List.of());
        List<UcbResumeData.ProfessionalExperienceData> result = new ArrayList<>();
        for (int index = 0; index < starts.size(); index++) {
            RowBounds row = rowBounds(text, starts, index, dataStart, section.to(), 75);
            List<Float> columns = text.columns(row, 4).orElse(tableColumns);
            Optional<LocalDate> startDate = parseMonthYear(cellText(text, row, columns, 2, 440, 500));
            String workPlace = cellText(text, row, columns, 0, 60, 250);
            String position = cellText(text, row, columns, 1, 250, 440);
            if (startDate.isPresent() && !workPlace.isBlank() && !position.isBlank()) {
                result.add(new UcbResumeData.ProfessionalExperienceData(
                        professionalStart,
                        workPlace,
                        position,
                        startDate.get(),
                        parseMonthYear(cellText(text, row, columns, 3, 500, 560)).orElse(null)
                ));
            }
        }
        return result;
    }

    private List<UcbResumeData.TeachingExperienceData> parseTeachingExperiences(
            DocumentText text,
            Section section
    ) {
        float dataStart = text.yOf("ASIGNATURA", section).orElse(section.from()) + 30;
        List<Integer> teachingYears = years(text.text(60, section.from(), 440, dataStart));
        LocalDate teachingStart = teachingYears.isEmpty() ? null : LocalDate.of(teachingYears.get(0), 1, 1);
        LocalDate ucbStart = teachingYears.size() < 2 ? null : LocalDate.of(teachingYears.get(1), 1, 1);
        List<Float> starts = dateRowStarts(text, 440, 505, dataStart, section.to(), false, true);
        List<Float> tableColumns = text.columns(dataStart, section.to(), 4).orElse(List.of());
        List<UcbResumeData.TeachingExperienceData> result = new ArrayList<>();
        for (int index = 0; index < starts.size(); index++) {
            RowBounds row = rowBounds(text, starts, index, dataStart, section.to(), 80);
            List<Float> columns = text.columns(row, 4).orElse(tableColumns);
            Optional<LocalDate> startDate = parseMonthYear(cellText(text, row, columns, 2, 440, 505));
            String subject = cleanTeachingSubject(cellText(text, row, columns, 0, 60, 245));
            String university = cleanTeachingUniversity(cellText(text, row, columns, 1, 245, 440));
            if (startDate.isPresent() && !subject.isBlank() && !university.isBlank()) {
                result.add(new UcbResumeData.TeachingExperienceData(
                        teachingStart,
                        ucbStart,
                        subject,
                        university,
                        startDate.get(),
                        parseMonthYear(cellText(text, row, columns, 3, 500, 560)).orElse(null)
                ));
            }
        }
        return result;
    }

    private List<UcbResumeData.CourseData> parseCourses(DocumentText text, Section section) {
        float dataStart = text.yOf("TITULO DEL CURSO/SEMINARIO", section).orElse(section.from()) + 5;
        List<Float> starts = dateRowStarts(text, 485, 560, dataStart, section.to(), false, true);
        List<Float> tableColumns = text.columns(dataStart, section.to(), 4).orElse(List.of());
        List<UcbResumeData.CourseData> result = new ArrayList<>();
        for (int index = 0; index < starts.size(); index++) {
            RowBounds row = rowBounds(text, starts, index, dataStart, section.to(), 90);
            List<Float> columns = text.columns(row, 4).orElse(tableColumns);
            String title = cellText(text, row, columns, 0, 60, 270);
            String institution = cellText(text, row, columns, 1, 270, 400);
            String place = cellText(text, row, columns, 2, 400, 490);
            if (title.isBlank() || institution.isBlank()) continue;
            String[] location = place.split("/", 2);
            result.add(new UcbResumeData.CourseData(
                    title,
                    institution,
                    emptyToNull(location.length > 0 ? location[0].trim() : null),
                    emptyToNull(location.length > 1 ? location[1].trim() : null)
            ));
        }
        return result;
    }

    private List<UcbResumeData.PublicationData> parsePublications(DocumentText text, Section section) {
        float dataStart = text.yOf("TITULO DEL LIBRO O PUBLICACION", section).orElse(section.from()) + 5;
        float dataEnd = text.yOf("TIPO REGISTRAR CODIGO", section).orElse(section.to());
        List<Float> starts = dateRowStarts(text, 420, 525, dataStart, dataEnd, false, true);
        List<Float> tableColumns = text.columns(dataStart, dataEnd, 4).orElse(List.of());
        List<UcbResumeData.PublicationData> result = new ArrayList<>();
        for (int index = 0; index < starts.size(); index++) {
            RowBounds row = rowBounds(text, starts, index, dataStart, dataEnd, 55);
            List<Float> columns = text.columns(row, 4).orElse(tableColumns);
            Optional<LocalDate> date = parseMonthYear(cellText(text, row, columns, 2, 420, 525));
            String title = cellText(text, row, columns, 0, 60, 325);
            if (date.isEmpty() || title.isBlank()) continue;
            result.add(new UcbResumeData.PublicationData(
                    publicationType(cellText(text, row, columns, 3, 510, 560)),
                    title,
                    emptyToNull(cellText(text, row, columns, 1, 325, 420)),
                    date.get()
            ));
        }
        return result;
    }

    private List<UcbResumeData.AuditActivityData> parseAuditActivities(DocumentText text, Section section) {
        float dataStart = text.yOf("TITULO DE LA CONSULTORIA/INVESTIGACION", section).orElse(section.from()) + 5;
        float dataEnd = text.yOf("TIPO (1) CONSULTORIA", section).orElse(section.to());
        List<Float> starts = dateRowStarts(text, 460, 560, dataStart, dataEnd, false, true);
        List<Float> tableColumns = text.columns(dataStart, dataEnd, 4).orElse(List.of());
        List<UcbResumeData.AuditActivityData> result = new ArrayList<>();
        for (int index = 0; index < starts.size(); index++) {
            RowBounds row = rowBounds(text, starts, index, dataStart, dataEnd, 60);
            List<Float> columns = text.columns(row, 4).orElse(tableColumns);
            Optional<LocalDate> date = parseMonthYear(cellText(text, row, columns, 3, 460, 560));
            String title = cellText(text, row, columns, 0, 60, 285);
            String organization = cellText(text, row, columns, 1, 285, 430);
            if (date.isEmpty() || title.isBlank() || organization.isBlank()) continue;
            result.add(new UcbResumeData.AuditActivityData(
                    digits(cellText(text, row, columns, 2, 430, 475)).startsWith("2") ? "Investigación" : "Consultoría",
                    title,
                    organization,
                    date.get()
            ));
        }
        return result;
    }

    private List<UcbResumeData.DistinctionData> parseDistinctions(DocumentText text, Section section) {
        float dataStart = text.yOf("TIPO DE DISTINCION", section).orElse(section.from()) + 5;
        float dataEnd = text.yOf("TIPO DE DISTINCION: INSTITUCIONAL", section).orElse(section.to());
        List<Float> starts = dateRowStarts(text, 470, 560, dataStart, dataEnd, false, true);
        List<Float> tableColumns = text.columns(dataStart, dataEnd, 5).orElse(List.of());
        List<UcbResumeData.DistinctionData> result = new ArrayList<>();
        for (int index = 0; index < starts.size(); index++) {
            RowBounds row = rowBounds(text, starts, index, dataStart, dataEnd, 48);
            List<Float> columns = text.columns(row, 5).orElse(tableColumns);
            Optional<LocalDate> date = parseMonthYear(cellText(text, row, columns, 4, 470, 560));
            String type = cellText(text, row, columns, 0, 60, 155);
            String distinctionClass = cellText(text, row, columns, 1, 155, 255);
            String organization = cellText(text, row, columns, 2, 255, 405);
            if (date.isPresent() && !type.isBlank() && !distinctionClass.isBlank() && !organization.isBlank()) {
                result.add(new UcbResumeData.DistinctionData(
                        type,
                        distinctionClass,
                        organization,
                        emptyToNull(cellText(text, row, columns, 3, 405, 490)),
                        date.get()
                ));
            }
        }
        return result;
    }

    private List<UcbResumeData.AffiliationData> parseAffiliations(DocumentText text, Section section) {
        float dataStart = text.yOf("INSTITUCION", section).orElse(section.from()) + 15;
        List<Float> starts = dateRowStarts(text, 475, 560, dataStart, section.to(), false, true);
        List<Float> tableColumns = text.columns(dataStart, section.to(), 3).orElse(List.of());
        List<UcbResumeData.AffiliationData> result = new ArrayList<>();
        for (int index = 0; index < starts.size(); index++) {
            RowBounds row = rowBounds(text, starts, index, dataStart, section.to(), 75);
            List<Float> columns = text.columns(row, 3).orElse(tableColumns);
            Optional<LocalDate> date = parseMonthYear(cellText(text, row, columns, 2, 475, 560));
            String institution = cellText(text, row, columns, 0, 60, 340);
            String condition = cellText(text, row, columns, 1, 340, 475);
            if (date.isPresent() && !institution.isBlank() && !condition.isBlank()) {
                result.add(new UcbResumeData.AffiliationData(institution, condition, date.get()));
            }
        }
        return result;
    }

    private List<UcbResumeData.WorkReferenceData> parseWorkReferences(DocumentText text, Section section) {
        float dataStart = text.yOf("NOMBRE COMPLETO", section).orElse(section.from()) + 8;
        List<Float> starts = new ArrayList<>();
        for (Line line : text.lines(370, dataStart, 485, section.to())) {
            if (digits(line.text()).length() >= 7) starts.add(line.y());
        }
        starts = groupStarts(starts);
        List<Float> tableColumns = text.columns(dataStart, section.to(), 6).orElse(List.of());
        List<UcbResumeData.WorkReferenceData> result = new ArrayList<>();
        for (int index = 0; index < starts.size(); index++) {
            RowBounds row = rowBounds(text, starts, index, dataStart, section.to(), 75);
            List<Float> columns = text.columns(row, 6).orElse(tableColumns);
            String name = cellText(text, row, columns, 0, 60, 150);
            if (name.isBlank()) continue;
            result.add(new UcbResumeData.WorkReferenceData(
                    name,
                    emptyToNull(cellText(text, row, columns, 1, 150, 210)),
                    emptyToNull(cellText(text, row, columns, 2, 210, 300)),
                    emptyToNull(cellText(text, row, columns, 3, 300, 380)),
                    emptyToNull(digits(cellText(text, row, columns, 4, 375, 460))),
                    emptyToNull(firstEmail(cellText(text, row, columns, 5, 450, 560)))
            ));
        }
        return result;
    }

    private List<UcbResumeData.RelativeData> parseRelatives(DocumentText text, Section section) {
        List<Float> starts = new ArrayList<>();
        for (Line line : text.lines(470, section.from(), 560, section.to())) {
            if (parseYear(line.text()).isPresent()) starts.add(line.y());
        }
        starts = groupStarts(starts);
        List<Float> tableColumns = text.columns(section.from(), section.to(), 3).orElse(List.of());
        List<UcbResumeData.RelativeData> result = new ArrayList<>();
        for (int index = 0; index < starts.size(); index++) {
            RowBounds row = rowBounds(text, starts, index, section.from(), section.to(), 45);
            List<Float> columns = text.columns(row, 3).orElse(tableColumns);
            String name = cellText(text, row, columns, 0, 60, 330);
            Short year = parseYear(cellText(text, row, columns, 2, 470, 560)).map(Integer::shortValue).orElse(null);
            if (!name.isBlank() && year != null) {
                result.add(new UcbResumeData.RelativeData(
                        name,
                        emptyToNull(cellText(text, row, columns, 1, 330, 470)),
                        year
                ));
            }
        }
        return result;
    }

    private List<Float> dateRowStarts(
            DocumentText text,
            float fromX,
            float toX,
            float fromY,
            float toY,
            boolean includePending,
            boolean includeYearOnly
    ) {
        List<Line> lines = text.lines(fromX, fromY, toX, toY);
        List<Float> candidates = new ArrayList<>();
        Float previousPrimary = null;
        for (Line line : lines) {
            DateSignal signal = dateSignal(line.text(), includePending);
            if (signal == DateSignal.PRIMARY) {
                candidates.add(line.y());
                previousPrimary = line.y();
            } else if (signal == DateSignal.YEAR_ONLY
                    && includeYearOnly
                    && (previousPrimary == null || line.y() - previousPrimary > 14f)) {
                candidates.add(line.y());
            }
        }
        return groupStarts(candidates);
    }

    private List<Float> groupStarts(List<Float> candidates) {
        List<Float> result = new ArrayList<>();
        Float previous = null;
        for (Float candidate : candidates.stream().sorted().toList()) {
            if (previous == null || candidate - previous > 2f) result.add(candidate);
            previous = candidate;
        }
        return result;
    }

    private DateSignal dateSignal(String value, boolean includePending) {
        String normalized = normalize(value);
        String compact = normalized.replaceAll("[^A-Z0-9]", "");
        if (includePending && (normalized.contains("PENDIENTE") || normalized.contains("TRAMITE"))) {
            return DateSignal.PRIMARY;
        }
        if (NUMERIC_MONTH_YEAR.matcher(normalized).find()
                || MONTHS.keySet().stream().anyMatch(compact::contains)) {
            return DateSignal.PRIMARY;
        }
        return YEAR.matcher(normalized).find()
                ? DateSignal.YEAR_ONLY
                : DateSignal.NONE;
    }

    private String cleanTeachingSubject(String value) {
        return value == null ? "" : value
                .replaceFirst("^\\(?[12]-?20\\d{2}\\)?\\s+", "")
                .replaceFirst("^20\\d{2}\\)\\s+", "")
                .trim();
    }

    private String cleanTeachingUniversity(String value) {
        if (value == null) return "";
        return value.replaceFirst("^Turno\\s+(?:Mañana|Noche|Tarde)\\s+(?=Universidad)", "").trim();
    }

    private RowBounds rowBounds(
            DocumentText text,
            List<Float> starts,
            int index,
            float dataStart,
            float dataEnd,
            float maximumHeight
    ) {
        float anchor = starts.get(index);
        Optional<RowBounds> tableRow = text.rowBounds(anchor, dataStart, dataEnd);
        if (tableRow.isPresent()) {
            RowBounds detected = tableRow.get();
            if (index + 1 < starts.size()
                    && pageOf(anchor) != pageOf(starts.get(index + 1))) {
                float nextPageStart = pageOf(starts.get(index + 1)) * PAGE_OFFSET;
                float continuationEnd = text.firstFullWidthBoundary(nextPageStart, starts.get(index + 1))
                        .orElse((anchor + starts.get(index + 1)) / 2f);
                return new RowBounds(
                        detected.from(),
                        continuationEnd - 1f,
                        detected.fromX(),
                        detected.toX()
                );
            }
            return detected;
        }
        float from = index == 0
                ? dataStart
                : (starts.get(index - 1) + anchor) / 2f;
        float to = index + 1 < starts.size()
                ? (anchor + starts.get(index + 1)) / 2f
                : Math.min(dataEnd, anchor + maximumHeight);
        return new RowBounds(from, to, Float.NaN, Float.NaN);
    }

    private int pageOf(float virtualY) {
        return (int) Math.floor(virtualY / PAGE_OFFSET);
    }

    private String cellText(
            DocumentText text,
            RowBounds row,
            List<Float> columns,
            int column,
            float fallbackFromX,
            float fallbackToX
    ) {
        if (columns.size() > column + 1) {
            float fromX = column == 0 ? columns.get(column) + 0.2f : columns.get(column) - 5f;
            float toX = column + 2 == columns.size()
                    ? columns.get(column + 1) - 0.2f
                    : columns.get(column + 1) - 5f;
            return text.text(fromX, row.from(), toX, row.to());
        }
        return text.text(fallbackFromX, row.from(), fallbackToX, row.to());
    }

    private Optional<LocalDate> parseMonthYear(String value) {
        String normalized = normalize(value);
        Matcher numeric = NUMERIC_MONTH_YEAR.matcher(normalized);
        if (numeric.find()) {
            return date(expandYear(Integer.parseInt(numeric.group(2))), Integer.parseInt(numeric.group(1)));
        }
        Matcher yearMatcher = YEAR.matcher(normalized);
        if (!yearMatcher.find()) return Optional.empty();
        int year = Integer.parseInt(yearMatcher.group());
        String compact = normalized.replaceAll("[^A-Z0-9]", "");
        int month = MONTHS.entrySet().stream()
                .filter(entry -> compact.contains(entry.getKey()))
                .map(Map.Entry::getValue)
                .findFirst()
                .orElse(1);
        return date(year, month);
    }

    private Optional<LocalDate> date(int year, int month) {
        try {
            return Optional.of(LocalDate.of(year, month, 1));
        } catch (DateTimeException exception) {
            return Optional.empty();
        }
    }

    private int expandYear(int year) {
        if (year >= 100) return year;
        int current = Year.now().getValue() % 100;
        return year <= current ? 2000 + year : 1900 + year;
    }

    private Optional<LocalDate> parseCompactDate(String value) {
        String numbers = digits(value);
        if (numbers.length() != 6 && numbers.length() != 8) return Optional.empty();
        try {
            int day = Integer.parseInt(numbers.substring(0, 2));
            int month = Integer.parseInt(numbers.substring(2, 4));
            int year;
            if (numbers.length() == 8) {
                year = Integer.parseInt(numbers.substring(4));
            } else {
                int shortYear = Integer.parseInt(numbers.substring(4));
                int current = Year.now().getValue() % 100;
                year = shortYear <= current ? 2000 + shortYear : 1900 + shortYear;
            }
            return Optional.of(LocalDate.of(year, month, day));
        } catch (DateTimeException | NumberFormatException exception) {
            return Optional.empty();
        }
    }

    private Optional<Integer> parseYear(String value) {
        Matcher matcher = YEAR.matcher(value == null ? "" : value);
        return matcher.find() ? Optional.of(Integer.parseInt(matcher.group())) : Optional.empty();
    }

    private List<Integer> years(String value) {
        List<Integer> result = new ArrayList<>();
        Matcher matcher = YEAR.matcher(value == null ? "" : value);
        while (matcher.find()) result.add(Integer.parseInt(matcher.group()));
        return result;
    }

    private String publicationType(String value) {
        return switch (digits(value)) {
            case "1" -> "Libro";
            case "2" -> "Artículo arbitrado";
            case "3" -> "Texto de materia";
            case "4" -> "Guía de materia";
            default -> "Artículo";
        };
    }

    private String firstEmail(String value) {
        Matcher matcher = EMAIL.matcher(value == null ? "" : value.replace(" ", ""));
        return matcher.find() ? matcher.group() : "";
    }

    private String digits(String value) {
        return value == null ? "" : value.replaceAll("\\D", "");
    }

    private String emptyToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static String normalize(String value) {
        return Normalizer.normalize(value == null ? "" : value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .replace('�', ' ')
                .toUpperCase(Locale.ROOT)
                .replaceAll("\\s+", " ")
                .trim();
    }

    private static Map<String, Integer> months() {
        Map<String, Integer> result = new LinkedHashMap<>();
        result.put("ENERO", 1);
        result.put("FEBRERO", 2);
        result.put("MARZO", 3);
        result.put("ABRIL", 4);
        result.put("MAYO", 5);
        result.put("JUNIO", 6);
        result.put("JULIO", 7);
        result.put("AGOSTO", 8);
        result.put("SEPTIEMBRE", 9);
        result.put("SEPTIEMBR", 9);
        result.put("OCTUBRE", 10);
        result.put("NOVIEMBRE", 11);
        result.put("DICIEMBRE", 12);
        return Map.copyOf(result);
    }

    private record Section(float from, float to) {
    }

    private record Glyph(float x, float y, float endX, String text) {
    }

    private record Line(float y, String text) {
    }

    private record RowBounds(float from, float to, float fromX, float toX) {
    }

    private record HorizontalRule(float y, float fromX, float toX) {
        float width() {
            return toX - fromX;
        }
    }

    private record VerticalRule(float x, float fromY, float toY) {
        float height() {
            return toY - fromY;
        }
    }

    private enum DateSignal {
        NONE,
        PRIMARY,
        YEAR_ONLY
    }

    private static final class PageText extends PDFTextStripper {
        private final List<Glyph> glyphs = new ArrayList<>();
        private List<HorizontalRule> horizontalRules = List.of();
        private List<VerticalRule> verticalRules = List.of();
        private String allText;

        private PageText(int page) throws IOException {
            setStartPage(page);
            setEndPage(page);
            setSortByPosition(true);
        }

        static PageText read(PDDocument document, int page) throws IOException {
            PageText result = new PageText(page);
            result.allText = result.getText(document);
            TableRuleExtractor rules = new TableRuleExtractor(document.getPage(page - 1));
            rules.processPage(document.getPage(page - 1));
            result.horizontalRules = rules.horizontalRules();
            result.verticalRules = rules.verticalRules();
            return result;
        }

        @Override
        protected void processTextPosition(TextPosition position) {
            glyphs.add(new Glyph(
                    position.getXDirAdj(),
                    position.getYDirAdj(),
                    position.getXDirAdj() + position.getWidthDirAdj(),
                    position.getUnicode()
            ));
            super.processTextPosition(position);
        }

        String allText() {
            return allText;
        }

        String text(float fromX, float fromY, float toX, float toY) {
            return collectLines(glyphs, fromX, fromY, toX, toY).stream()
                    .map(Line::text)
                    .reduce((left, right) -> left + " " + right)
                    .orElse("")
                    .replaceAll("\\s+", " ")
                    .trim();
        }

        Optional<Float> xOf(String value, float fromY, float toY) {
            return glyphs.stream()
                    .filter(glyph -> glyph.y() >= fromY && glyph.y() < toY)
                    .filter(glyph -> glyph.text().trim().equalsIgnoreCase(value))
                    .map(Glyph::x)
                    .findFirst();
        }

        List<Float> xValuesOf(String value, float fromY, float toY) {
            return glyphs.stream()
                    .filter(glyph -> glyph.y() >= fromY && glyph.y() < toY)
                    .filter(glyph -> glyph.text().trim().equalsIgnoreCase(value))
                    .map(Glyph::x)
                    .sorted()
                    .toList();
        }

        Optional<Float> yOf(String marker, float fromY, float toY) {
            String expected = normalize(marker);
            return collectLines(glyphs, 0, fromY, 612, toY).stream()
                    .filter(line -> normalize(line.text()).contains(expected))
                    .map(Line::y)
                    .findFirst();
        }
    }

    private static final class DocumentText {
        private final List<Glyph> glyphs;
        private final List<Line> allLines;
        private final List<HorizontalRule> horizontalRules;
        private final List<VerticalRule> verticalRules;
        private final String allText;
        private final float maximumY;

        DocumentText(List<PageText> pages) {
            List<Glyph> collected = new ArrayList<>();
            List<HorizontalRule> collectedHorizontal = new ArrayList<>();
            List<VerticalRule> collectedVertical = new ArrayList<>();
            StringBuilder completeText = new StringBuilder();
            for (int index = 0; index < pages.size(); index++) {
                float offset = index * PAGE_OFFSET;
                for (Glyph glyph : pages.get(index).glyphs) {
                    collected.add(new Glyph(glyph.x(), glyph.y() + offset, glyph.endX(), glyph.text()));
                }
                for (HorizontalRule rule : pages.get(index).horizontalRules) {
                    collectedHorizontal.add(new HorizontalRule(rule.y() + offset, rule.fromX(), rule.toX()));
                }
                for (VerticalRule rule : pages.get(index).verticalRules) {
                    collectedVertical.add(new VerticalRule(rule.x(), rule.fromY() + offset, rule.toY() + offset));
                }
                completeText.append(pages.get(index).allText()).append('\n');
            }
            glyphs = List.copyOf(collected);
            horizontalRules = List.copyOf(collectedHorizontal);
            verticalRules = List.copyOf(collectedVertical);
            allLines = collectLines(glyphs, 0, 0, 612, Float.MAX_VALUE);
            allText = completeText.toString();
            maximumY = pages.size() * PAGE_OFFSET;
        }

        String allText() {
            return allText;
        }

        Section section(String marker, String nextMarker) {
            float from = yOf(marker, 0, maximumY).orElseThrow(() -> invalidSection(marker));
            float to = yOf(nextMarker, from + 1, maximumY).orElseThrow(() -> invalidSection(nextMarker));
            return new Section(from, to);
        }

        Section sectionToEnd(String marker) {
            float from = yOf(marker, 0, maximumY).orElseThrow(() -> invalidSection(marker));
            return new Section(from, maximumY);
        }

        Optional<Float> yOf(String marker, Section section) {
            return yOf(marker, section.from(), section.to());
        }

        Optional<Float> yOf(String marker, float from, float to) {
            String expected = normalize(marker);
            return allLines.stream()
                    .filter(line -> line.y() >= from && line.y() < to)
                    .filter(line -> normalize(line.text()).contains(expected))
                    .map(Line::y)
                    .findFirst();
        }

        String text(float fromX, float fromY, float toX, float toY) {
            return lines(fromX, fromY, toX, toY).stream()
                    .map(Line::text)
                    .reduce((left, right) -> left + " " + right)
                    .orElse("")
                    .replaceAll("\\s+", " ")
                    .trim();
        }

        List<Line> lines(float fromX, float fromY, float toX, float toY) {
            return collectLines(glyphs, fromX, fromY, toX, toY);
        }

        Optional<Float> xOf(String value, float fromX, float fromY, float toX, float toY) {
            return glyphs.stream()
                    .filter(glyph -> glyph.x() >= fromX && glyph.x() < toX)
                    .filter(glyph -> glyph.y() >= fromY && glyph.y() < toY)
                    .filter(glyph -> glyph.text().trim().equalsIgnoreCase(value))
                    .map(Glyph::x)
                    .findFirst();
        }

        Optional<RowBounds> rowBounds(float anchorY, float fromY, float toY) {
            List<HorizontalRule> candidates = horizontalRules.stream()
                    .filter(rule -> rule.y() >= fromY - 40f && rule.y() <= toY)
                    // Only a rule that spans the complete table can delimit a
                    // record. Partial rules are common when Word merges cells
                    // with different row spans and must not cut multiline text.
                    .filter(rule -> rule.width() >= 350f)
                    .toList();
            Optional<HorizontalRule> upper = candidates.stream()
                    .filter(rule -> rule.y() < anchorY - 1f)
                    .max(Comparator.comparing(HorizontalRule::y));
            Optional<HorizontalRule> lower = candidates.stream()
                    .filter(rule -> rule.y() > anchorY + 1f)
                    .min(Comparator.comparing(HorizontalRule::y));
            if (upper.isEmpty() || lower.isEmpty() || lower.get().y() - upper.get().y() > 220f) {
                return Optional.empty();
            }
            float fromX = Math.max(upper.get().fromX(), lower.get().fromX());
            float toX = Math.min(upper.get().toX(), lower.get().toX());
            return Optional.of(new RowBounds(
                    upper.get().y() + 1f,
                    lower.get().y() - 1f,
                    fromX,
                    toX
            ));
        }

        Optional<Float> firstFullWidthBoundary(float fromY, float toY) {
            List<Float> boundaries = horizontalRules.stream()
                    .filter(rule -> rule.y() > fromY + 1f && rule.y() < toY)
                    .filter(rule -> rule.width() >= 350f)
                    .map(HorizontalRule::y)
                    .sorted()
                    .toList();
            List<Float> distinct = clusterBoundaries(boundaries);
            if (distinct.isEmpty()) return Optional.empty();
            return Optional.of(distinct.size() > 1 ? distinct.get(1) : distinct.get(0));
        }

        Optional<List<Float>> columns(RowBounds row, int expectedColumns) {
            float rowHeight = row.to() - row.from();
            if (rowHeight <= 0) return Optional.empty();
            Map<Integer, List<VerticalRule>> grouped = new LinkedHashMap<>();
            for (VerticalRule rule : verticalRules) {
                float overlap = Math.min(row.to(), rule.toY()) - Math.max(row.from(), rule.fromY());
                if (overlap < 0.05f) continue;
                int key = Math.round(rule.x());
                grouped.computeIfAbsent(key, ignored -> new ArrayList<>()).add(rule);
            }
            List<Float> rawBoundaries = grouped.entrySet().stream()
                    .filter(entry -> entry.getKey() >= 40 && entry.getKey() <= 575)
                    .filter(entry -> coveredHeight(entry.getValue(), row) >= rowHeight * 0.55f)
                    .map(entry -> (float) entry.getKey())
                    .sorted()
                    .toList();
            List<Float> boundaries = clusterBoundaries(rawBoundaries).stream()
                    .filter(x -> Float.isNaN(row.fromX()) || x >= row.fromX() - 2f)
                    .filter(x -> Float.isNaN(row.toX()) || x <= row.toX() + 2f)
                    .toList();
            if (boundaries.size() > expectedColumns + 1) {
                boundaries = bestBoundaryWindow(boundaries, expectedColumns + 1);
            }
            if (boundaries.size() != expectedColumns + 1) return Optional.empty();
            return Optional.of(boundaries);
        }

        Optional<List<Float>> columns(float fromY, float toY, int expectedColumns) {
            List<HorizontalRule> rules = horizontalRules.stream()
                    .filter(rule -> rule.y() >= fromY - 40f && rule.y() <= toY)
                    .filter(rule -> rule.width() >= 350f)
                    .sorted(Comparator.comparing(HorizontalRule::y))
                    .toList();
            for (int index = 0; index + 1 < rules.size(); index++) {
                HorizontalRule upper = rules.get(index);
                HorizontalRule lower = rules.get(index + 1);
                float height = lower.y() - upper.y();
                if (height < 5f || height > 220f) continue;
                RowBounds row = new RowBounds(
                        upper.y() + 1f,
                        lower.y() - 1f,
                        Math.max(upper.fromX(), lower.fromX()),
                        Math.min(upper.toX(), lower.toX())
                );
                Optional<List<Float>> detected = columns(row, expectedColumns);
                if (detected.isPresent()) return detected;
            }
            return Optional.empty();
        }

        private List<Float> bestBoundaryWindow(List<Float> boundaries, int size) {
            List<Float> best = List.of();
            float bestMinimumGap = -1f;
            float bestSpan = -1f;
            for (int start = 0; start + size <= boundaries.size(); start++) {
                List<Float> candidate = boundaries.subList(start, start + size);
                float minimumGap = Float.MAX_VALUE;
                for (int index = 1; index < candidate.size(); index++) {
                    minimumGap = Math.min(minimumGap, candidate.get(index) - candidate.get(index - 1));
                }
                float span = candidate.get(candidate.size() - 1) - candidate.get(0);
                if (minimumGap > bestMinimumGap || (minimumGap == bestMinimumGap && span > bestSpan)) {
                    best = List.copyOf(candidate);
                    bestMinimumGap = minimumGap;
                    bestSpan = span;
                }
            }
            return best;
        }

        private List<Float> clusterBoundaries(List<Float> values) {
            List<List<Float>> groups = new ArrayList<>();
            for (Float value : values) {
                if (groups.isEmpty()
                        || value - groups.get(groups.size() - 1).get(groups.get(groups.size() - 1).size() - 1) > 2.1f) {
                    groups.add(new ArrayList<>());
                }
                groups.get(groups.size() - 1).add(value);
            }
            return groups.stream()
                    .map(group -> group.stream().reduce(0f, Float::sum) / group.size())
                    .toList();
        }

        private float coveredHeight(List<VerticalRule> rules, RowBounds row) {
            List<float[]> intervals = rules.stream()
                    .map(rule -> new float[]{Math.max(row.from(), rule.fromY()), Math.min(row.to(), rule.toY())})
                    .filter(interval -> interval[1] > interval[0])
                    .sorted(Comparator.comparingDouble(interval -> interval[0]))
                    .toList();
            float covered = 0;
            float start = Float.NaN;
            float end = Float.NaN;
            for (float[] interval : intervals) {
                if (Float.isNaN(start)) {
                    start = interval[0];
                    end = interval[1];
                } else if (interval[0] <= end + 1f) {
                    end = Math.max(end, interval[1]);
                } else {
                    covered += end - start;
                    start = interval[0];
                    end = interval[1];
                }
            }
            if (!Float.isNaN(start)) covered += end - start;
            return covered;
        }

        private InvalidUcbResumeFormatException invalidSection(String marker) {
            return new InvalidUcbResumeFormatException(
                    "El formato UCB V.24 no contiene la sección esperada: " + marker
            );
        }
    }

    private static final class TableRuleExtractor extends PDFGraphicsStreamEngine {
        private final float pageHeight;
        private final List<HorizontalRule> horizontal = new ArrayList<>();
        private final List<VerticalRule> vertical = new ArrayList<>();
        private Point2D current;

        private TableRuleExtractor(PDPage page) {
            super(page);
            pageHeight = page.getCropBox().getHeight();
        }

        List<HorizontalRule> horizontalRules() {
            return mergeHorizontal(horizontal);
        }

        List<VerticalRule> verticalRules() {
            return mergeVertical(vertical);
        }

        @Override
        public void appendRectangle(Point2D p0, Point2D p1, Point2D p2, Point2D p3) {
            addSegment(p0, p1);
            addSegment(p1, p2);
            addSegment(p2, p3);
            addSegment(p3, p0);
        }

        @Override
        public void drawImage(PDImage image) {
        }

        @Override
        public void clip(int windingRule) {
        }

        @Override
        public void moveTo(float x, float y) {
            current = new Point2D.Float(x, y);
        }

        @Override
        public void lineTo(float x, float y) {
            Point2D next = new Point2D.Float(x, y);
            if (current != null) addSegment(current, next);
            current = next;
        }

        @Override
        public void curveTo(float x1, float y1, float x2, float y2, float x3, float y3) {
            current = new Point2D.Float(x3, y3);
        }

        @Override
        public Point2D getCurrentPoint() {
            return current;
        }

        @Override
        public void closePath() {
        }

        @Override
        public void endPath() {
            current = null;
        }

        @Override
        public void strokePath() {
            current = null;
        }

        @Override
        public void fillPath(int windingRule) {
            current = null;
        }

        @Override
        public void fillAndStrokePath(int windingRule) {
            current = null;
        }

        @Override
        public void shadingFill(COSName shadingName) {
        }

        private void addSegment(Point2D start, Point2D end) {
            float x0 = (float) start.getX();
            float x1 = (float) end.getX();
            float y0 = pageHeight - (float) start.getY();
            float y1 = pageHeight - (float) end.getY();
            if (Math.abs(y0 - y1) <= 0.8f && Math.abs(x1 - x0) >= 0.1f) {
                horizontal.add(new HorizontalRule((y0 + y1) / 2f, Math.min(x0, x1), Math.max(x0, x1)));
            } else if (Math.abs(x0 - x1) <= 0.8f && Math.abs(y1 - y0) >= 0.1f) {
                vertical.add(new VerticalRule((x0 + x1) / 2f, Math.min(y0, y1), Math.max(y0, y1)));
            }
        }

        private List<HorizontalRule> mergeHorizontal(List<HorizontalRule> source) {
            Map<Integer, List<HorizontalRule>> grouped = new LinkedHashMap<>();
            source.stream()
                    .sorted(Comparator.comparing(HorizontalRule::y))
                    .forEach(rule -> grouped.computeIfAbsent(Math.round(rule.y()), ignored -> new ArrayList<>()).add(rule));
            List<HorizontalRule> result = new ArrayList<>();
            for (List<HorizontalRule> rules : grouped.values()) {
                float y = rules.stream().map(HorizontalRule::y).reduce(0f, Float::sum) / rules.size();
                float fromX = rules.stream().map(HorizontalRule::fromX).min(Float::compare).orElse(0f);
                float toX = rules.stream().map(HorizontalRule::toX).max(Float::compare).orElse(0f);
                if (toX - fromX >= 30f) result.add(new HorizontalRule(y, fromX, toX));
            }
            return List.copyOf(result);
        }

        private List<VerticalRule> mergeVertical(List<VerticalRule> source) {
            Map<Integer, List<VerticalRule>> grouped = new LinkedHashMap<>();
            source.stream()
                    .sorted(Comparator.comparing(VerticalRule::x))
                    .forEach(rule -> grouped.computeIfAbsent(Math.round(rule.x()), ignored -> new ArrayList<>()).add(rule));
            List<VerticalRule> result = new ArrayList<>();
            for (List<VerticalRule> rules : grouped.values()) {
                float x = rules.stream().map(VerticalRule::x).reduce(0f, Float::sum) / rules.size();
                for (VerticalRule rule : rules) {
                    result.add(new VerticalRule(x, rule.fromY(), rule.toY()));
                }
            }
            return List.copyOf(result);
        }
    }

    private static List<Line> collectLines(
            List<Glyph> source,
            float fromX,
            float fromY,
            float toX,
            float toY
    ) {
        List<Glyph> selected = source.stream()
                .filter(glyph -> glyph.x() >= fromX && glyph.x() < toX)
                .filter(glyph -> glyph.y() >= fromY && glyph.y() < toY)
                .sorted(Comparator.comparing(Glyph::y).thenComparing(Glyph::x))
                .toList();
        List<List<Glyph>> grouped = new ArrayList<>();
        for (Glyph glyph : selected) {
            if (grouped.isEmpty()
                    || Math.abs(grouped.get(grouped.size() - 1).get(0).y() - glyph.y()) > 1.5f) {
                grouped.add(new ArrayList<>());
            }
            grouped.get(grouped.size() - 1).add(glyph);
        }
        List<Line> result = new ArrayList<>();
        for (List<Glyph> group : grouped) {
            group.sort(Comparator.comparing(Glyph::x));
            StringBuilder value = new StringBuilder();
            float previousEnd = -1;
            for (Glyph glyph : group) {
                if (previousEnd >= 0 && glyph.x() - previousEnd > 1.7f) value.append(' ');
                value.append(glyph.text());
                previousEnd = glyph.endX();
            }
            String text = value.toString().replaceAll("\\s+", " ").trim();
            if (!text.isBlank()) result.add(new Line(group.get(0).y(), text));
        }
        return result;
    }
}
