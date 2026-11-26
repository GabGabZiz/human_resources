package bo.ucb.rrhh.reclutamiento.candidate.application;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.pdfbox.text.TextPosition;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.Year;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class UcbResumePdfParser {

    private static final Pattern MONTH_YEAR = Pattern.compile("(0[1-9]|1[0-2])\\s*/\\s*((?:19|20)\\d{2})");
    private static final Pattern EMAIL = Pattern.compile("[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}", Pattern.CASE_INSENSITIVE);
    private static final Pattern YEAR = Pattern.compile("(?:19|20)\\d{2}");
    private final UcbResumeV24PdfParser v24Parser = new UcbResumeV24PdfParser();

    public UcbResumeData parse(byte[] content) {
        try (PDDocument document = Loader.loadPDF(content)) {
            if (isV24(document)) {
                return v24Parser.parse(document);
            }
            if (document.getNumberOfPages() < 5) {
                throw new InvalidUcbResumeFormatException(
                        "El formato UCB V.23 debe contener al menos las cinco páginas del formulario"
                );
            }

            List<PageText> pages = new ArrayList<>();
            for (int page = 1; page <= 5; page++) {
                pages.add(PageText.read(document, page));
            }
            validateTemplate(pages);

            List<String> warnings = new ArrayList<>();
            if (pages.stream().anyMatch(page -> page.allText().contains("\uFFFD"))) {
                warnings.add(
                        "El PDF contiene caracteres que su fuente no permite interpretar con exactitud; "
                                + "revisa los textos extraídos que incluyen el símbolo de reemplazo."
                );
            }
            UcbResumeData.Personal personal = parsePersonal(pages.get(0), warnings);
            return new UcbResumeData(
                    personal,
                    parseAcademicGrades(pages.get(0), warnings),
                    parseLanguages(pages.get(0)),
                    parseCurrentJob(pages.get(1), warnings),
                    parseProfessionalExperiences(pages.get(1), warnings),
                    parseTeachingExperiences(pages.get(1), warnings),
                    parseCourses(pages.get(1)),
                    parsePublications(pages.get(1), warnings),
                    parseAuditActivities(pages.get(2), pages.get(3), warnings),
                    parseDistinctions(pages.get(3), warnings),
                    parseAffiliations(pages.get(4), warnings),
                    parseWorkReferences(pages.get(4)),
                    parseRelatives(pages.get(4)),
                    List.copyOf(warnings)
            );
        } catch (InvalidUcbResumeFormatException exception) {
            throw exception;
        } catch (IOException exception) {
            throw new InvalidUcbResumeFormatException("No fue posible leer el contenido del PDF", exception);
        }
    }

    private boolean isV24(PDDocument document) throws IOException {
        if (document.getNumberOfPages() == 0) return false;
        PDFTextStripper stripper = new PDFTextStripper();
        stripper.setStartPage(1);
        stripper.setEndPage(1);
        stripper.setSortByPosition(true);
        String firstPage = normalize(stripper.getText(document));
        return firstPage.contains("(V.24)")
                || firstPage.contains("RECURSOS HUMANOS V.24")
                || firstPage.contains("RECURSOS HUMANOS (V.24)");
    }

    private void validateTemplate(List<PageText> pages) {
        String first = normalize(pages.get(0).allText());
        String second = normalize(pages.get(1).allText());
        String fifth = normalize(pages.get(4).allText());
        if (!first.contains("HOJA DE VIDA")
                || !first.contains("DATOS PERSONALES")
                || !first.contains("FORMACION ACADEMICA")
                || !second.contains("EXPERIENCIA PROFESIONAL")
                || !second.contains("EXPERIENCIA DOCENTE")
                || !fifth.contains("REFERENCIAS LABORALES")) {
            throw new InvalidUcbResumeFormatException(
                    "El PDF no corresponde al formato estándar de hoja de vida de la UCB o no contiene texto seleccionable"
            );
        }
    }

    private UcbResumeData.Personal parsePersonal(PageText page, List<String> warnings) {
        String firstLastName = page.text(70, 194, 180, 209);
        String secondLastName = page.text(180, 194, 290, 209);
        String names = page.text(290, 194, 395, 209);
        String marriedLastName = page.text(395, 194, 530, 209);
        String documentNumber = digits(page.text(70, 240, 185, 255));
        String documentIssuedIn = page.text(185, 240, 315, 255);

        float documentX = page.xOf("X", 240, 255).orElse(335f);
        String documentType = documentX < 365 ? "CI" : documentX < 425 ? "CI_EXTRANJERO" : documentX < 480 ? "RUN" : "PASAPORTE";

        List<Float> personalMarks = page.xValuesOf("X", 283, 300);
        String gender = personalMarks.stream().filter(x -> x < 210).findFirst()
                .map(x -> x < 155 ? "M" : "F").orElse(null);
        String maritalStatus = personalMarks.stream().filter(x -> x >= 210).findFirst()
                .map(x -> x < 315 ? "SOLTERO" : x < 390 ? "CASADO" : x < 465 ? "DIVORCIADO" : "VIUDO")
                .orElse(null);

        LocalDate birthdate = parseCompactDate(page.text(70, 326, 210, 342)).orElse(null);
        if (birthdate == null) warnings.add("No se pudo interpretar la fecha de nacimiento.");

        String birthPlace = page.text(210, 326, 375, 342);
        String nationality = page.text(375, 326, 535, 342);
        String address = page.text(70, 365, 350, 381);
        String zone = page.text(350, 365, 370, 381);
        String pensionFund = page.text(370, 365, 445, 381);
        String homeTelephone = digits(page.text(70, 404, 205, 420));
        String cellphone = digits(page.text(205, 404, 365, 420));
        String email = firstEmail(page.text(365, 404, 535, 420));

        if (firstLastName.isBlank() || names.isBlank() || documentNumber.isBlank()) {
            throw new InvalidUcbResumeFormatException(
                    "No se pudieron identificar el nombre y el documento en la sección de datos personales"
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

    private List<UcbResumeData.AcademicGradeData> parseAcademicGrades(PageText page, List<String> warnings) {
        List<Line> dates = page.lines(465, 520, 520, 605).stream()
                .filter(line -> MONTH_YEAR.matcher(line.text()).find() || normalize(line.text()).contains("PENDIENTE"))
                .toList();
        List<UcbResumeData.AcademicGradeData> result = new ArrayList<>();
        for (int index = 0; index < dates.size(); index++) {
            float from = dates.get(index).y() - 3;
            float to = index + 1 < dates.size() ? dates.get(index + 1).y() - 3 : 605;
            Optional<LocalDate> date = parseMonthYear(page.text(465, from, 520, to));
            if (date.isEmpty()) {
                warnings.add("Se omitió un grado académico sin fecha de titulación completa.");
                continue;
            }
            String title = page.text(95, from, 235, to).replace("**", "").trim();
            String institution = page.text(235, from, 390, to);
            String grade = page.text(390, from, 465, to);
            if (!title.isBlank() && !institution.isBlank() && !grade.isBlank()) {
                result.add(new UcbResumeData.AcademicGradeData(title, institution, grade, date.get()));
            }
        }
        return result;
    }

    private List<UcbResumeData.LanguageData> parseLanguages(PageText page) {
        List<UcbResumeData.LanguageData> result = new ArrayList<>();
        for (Line line : page.lines(95, 685, 515, 720)) {
            String name = page.text(95, line.y() - 3, 205, line.y() + 4);
            if (name.isBlank()) continue;
            result.add(new UcbResumeData.LanguageData(
                    name,
                    languageLevel(page, 205, 305, line.y()),
                    languageLevel(page, 305, 405, line.y()),
                    languageLevel(page, 405, 515, line.y())
            ));
        }
        return result;
    }

    private String languageLevel(PageText page, float fromX, float toX, float y) {
        Optional<Float> mark = page.xOf("X", fromX, y - 4, toX, y + 5);
        if (mark.isEmpty()) return "NO_ESPECIFICADO";
        float relative = (mark.get() - fromX) / (toX - fromX);
        return relative < 0.34 ? "AVANZADO" : relative < 0.67 ? "MEDIO" : "BASICO";
    }

    private UcbResumeData.CurrentJobData parseCurrentJob(PageText page, List<String> warnings) {
        String employer = page.text(60, 100, 270, 147);
        String position = page.text(270, 100, 410, 147);
        String phone = emptyToNull(digits(page.text(405, 100, 515, 147)));
        String address = emptyToNull(page.text(60, 160, 350, 184));
        LocalDate date = parseCompactDate(page.text(350, 160, 515, 184)).orElse(null);
        if (employer.isBlank() && position.isBlank() && phone == null && address == null && date == null) return null;
        if (employer.isBlank()) warnings.add("Revisa el trabajo actual: no se pudo interpretar la entidad empleadora.");
        if (position.isBlank()) warnings.add("Revisa el trabajo actual: no se pudo interpretar la ocupación o cargo.");
        if (date == null) warnings.add("Revisa el trabajo actual: no se pudo interpretar la fecha de incorporación.");
        return new UcbResumeData.CurrentJobData(
                emptyToNull(employer),
                emptyToNull(position),
                phone,
                address,
                date
        );
    }

    private List<UcbResumeData.ProfessionalExperienceData> parseProfessionalExperiences(PageText page, List<String> warnings) {
        LocalDate professionalStart = parseYear(page.text(60, 245, 300, 262)).map(year -> LocalDate.of(year, 1, 1)).orElse(null);
        List<Line> starts = page.lines(430, 290, 490, 360).stream()
                .filter(line -> MONTH_YEAR.matcher(line.text()).find()).toList();
        List<UcbResumeData.ProfessionalExperienceData> result = new ArrayList<>();
        for (Line start : starts) {
            float y1 = start.y() - 4;
            float y2 = start.y() + 5;
            Optional<LocalDate> startDate = parseMonthYear(page.text(430, y1, 490, y2));
            if (startDate.isEmpty()) continue;
            String workPlace = page.text(60, y1, 250, y2);
            String position = page.text(250, y1, 430, y2);
            LocalDate endDate = parseMonthYear(page.text(490, y1, 555, y2)).orElse(null);
            if (!workPlace.isBlank() && !position.isBlank()) {
                result.add(new UcbResumeData.ProfessionalExperienceData(
                        professionalStart, workPlace, position, startDate.get(), endDate
                ));
            }
        }
        return result;
    }

    private List<UcbResumeData.TeachingExperienceData> parseTeachingExperiences(PageText page, List<String> warnings) {
        LocalDate teachingStart = parseYear(page.text(60, 407, 300, 422)).map(year -> LocalDate.of(year, 1, 1)).orElse(null);
        LocalDate ucbStart = parseYear(page.text(60, 420, 300, 433)).map(year -> LocalDate.of(year, 1, 1)).orElse(null);
        List<Line> starts = page.lines(440, 475, 505, 555).stream()
                .filter(line -> MONTH_YEAR.matcher(line.text()).find()).toList();
        List<UcbResumeData.TeachingExperienceData> result = new ArrayList<>();
        for (Line start : starts) {
            float y1 = start.y() - 4;
            float y2 = start.y() + 5;
            Optional<LocalDate> startDate = parseMonthYear(page.text(440, y1, 505, y2));
            if (startDate.isEmpty()) continue;
            String subject = page.text(60, y1, 245, y2);
            String university = page.text(245, y1, 440, y2);
            LocalDate endDate = parseMonthYear(page.text(500, y1, 555, y2)).orElse(null);
            if (!subject.isBlank() && !university.isBlank()) {
                result.add(new UcbResumeData.TeachingExperienceData(
                        teachingStart, ucbStart, subject, university, startDate.get(), endDate
                ));
            }
        }
        return result;
    }

    private List<UcbResumeData.CourseData> parseCourses(PageText page) {
        String title = page.text(60, 605, 270, 628);
        String institution = page.text(270, 605, 405, 628);
        String place = page.text(405, 605, 500, 628);
        if (title.isBlank() || institution.isBlank()) return List.of();
        String[] location = place.split("/", 2);
        return List.of(new UcbResumeData.CourseData(
                title,
                institution,
                emptyToNull(location.length > 0 ? location[0].trim() : null),
                emptyToNull(location.length > 1 ? location[1].trim() : null)
        ));
    }

    private List<UcbResumeData.PublicationData> parsePublications(PageText page, List<String> warnings) {
        List<Line> dates = page.lines(440, 695, 505, 725).stream()
                .filter(line -> MONTH_YEAR.matcher(line.text()).find()).toList();
        List<UcbResumeData.PublicationData> result = new ArrayList<>();
        for (Line dateLine : dates) {
            float y1 = dateLine.y() - 4;
            float y2 = dateLine.y() + 5;
            Optional<LocalDate> date = parseMonthYear(dateLine.text());
            if (date.isEmpty()) continue;
            String title = page.text(60, y1, 330, y2);
            if (title.isBlank()) continue;
            result.add(new UcbResumeData.PublicationData(
                    publicationType(page.text(500, y1, 555, y2)),
                    title,
                    emptyToNull(page.text(330, y1, 440, y2)),
                    date.get()
            ));
        }
        return result;
    }

    private List<UcbResumeData.AuditActivityData> parseAuditActivities(
            PageText third,
            PageText fourth,
            List<String> warnings
    ) {
        List<UcbResumeData.AuditActivityData> result = new ArrayList<>();
        result.addAll(parseAuditPage(third, 130, 760));
        result.addAll(parseAuditPage(fourth, 90, 575));
        return result;
    }

    private List<UcbResumeData.AuditActivityData> parseAuditPage(PageText page, float fromY, float toY) {
        List<Line> starts = page.lines(415, fromY, 460, toY).stream()
                .filter(line -> line.text().trim().matches("[12]")).toList();
        List<UcbResumeData.AuditActivityData> result = new ArrayList<>();
        for (int index = 0; index < starts.size(); index++) {
            float from = starts.get(index).y() - 4;
            float to = index + 1 < starts.size() ? starts.get(index + 1).y() - 4 : toY;
            Optional<LocalDate> date = parseMonthYear(page.text(460, from, 560, to));
            String title = page.text(60, from, 275, to);
            String organization = page.text(275, from, 415, to);
            if (date.isPresent() && !title.isBlank() && !organization.isBlank()) {
                String type = starts.get(index).text().trim().equals("2") ? "Investigación" : "Consultoría";
                result.add(new UcbResumeData.AuditActivityData(type, title, organization, date.get()));
            }
        }
        return result;
    }

    private List<UcbResumeData.DistinctionData> parseDistinctions(PageText page, List<String> warnings) {
        List<Line> dates = page.lines(480, 645, 545, 748).stream()
                .filter(line -> MONTH_YEAR.matcher(line.text()).find()).toList();
        List<UcbResumeData.DistinctionData> result = new ArrayList<>();
        for (int index = 0; index < dates.size(); index++) {
            float from = dates.get(index).y() - 4;
            float to = index + 1 < dates.size() ? dates.get(index + 1).y() - 4 : 748;
            Optional<LocalDate> date = parseMonthYear(dates.get(index).text());
            String type = page.text(60, from, 155, to);
            String distinctionClass = page.text(155, from, 255, to);
            String organization = page.text(255, from, 395, to);
            if (date.isPresent() && !type.isBlank() && !distinctionClass.isBlank() && !organization.isBlank()) {
                result.add(new UcbResumeData.DistinctionData(
                        type, distinctionClass, organization,
                        emptyToNull(page.text(395, from, 490, to)), date.get()
                ));
            }
        }
        return result;
    }

    private List<UcbResumeData.AffiliationData> parseAffiliations(PageText page, List<String> warnings) {
        List<Line> dates = page.lines(475, 135, 540, 170).stream()
                .filter(line -> MONTH_YEAR.matcher(line.text()).find()).toList();
        List<UcbResumeData.AffiliationData> result = new ArrayList<>();
        for (Line line : dates) {
            float y1 = line.y() - 4;
            float y2 = line.y() + 5;
            Optional<LocalDate> date = parseMonthYear(line.text());
            String institution = page.text(60, y1, 330, y2);
            String condition = page.text(330, y1, 475, y2);
            if (date.isPresent() && !institution.isBlank() && !condition.isBlank()) {
                result.add(new UcbResumeData.AffiliationData(institution, condition, date.get()));
            }
        }
        return result;
    }

    private List<UcbResumeData.WorkReferenceData> parseWorkReferences(PageText page) {
        List<Line> starts = page.lines(60, 210, 150, 282).stream()
                .filter(line -> !line.text().isBlank()).toList();
        List<UcbResumeData.WorkReferenceData> result = new ArrayList<>();
        for (int index = 0; index < starts.size(); index++) {
            float from = starts.get(index).y() - 4;
            float to = index + 1 < starts.size() ? starts.get(index + 1).y() - 4 : 282;
            String name = page.text(60, from, 150, to);
            if (name.isBlank()) continue;
            String contact = page.text(455, from, 555, to);
            result.add(new UcbResumeData.WorkReferenceData(
                    name,
                    emptyToNull(page.text(150, from, 215, to)),
                    emptyToNull(page.text(215, from, 300, to)),
                    emptyToNull(page.text(300, from, 385, to)),
                    emptyToNull(digits(page.text(385, from, 455, to))),
                    emptyToNull(firstEmail(contact))
            ));
        }
        return result;
    }

    private List<UcbResumeData.RelativeData> parseRelatives(PageText page) {
        if (page.xOf("X", 350, 370, 480, 388).isEmpty()) return List.of();
        List<UcbResumeData.RelativeData> result = new ArrayList<>();
        for (Line line : page.lines(60, 407, 330, 435)) {
            String name = page.text(60, line.y() - 4, 330, line.y() + 5);
            if (name.isBlank()) continue;
            Short year = parseYear(page.text(470, line.y() - 4, 545, line.y() + 5))
                    .map(Integer::shortValue).orElse(null);
            result.add(new UcbResumeData.RelativeData(
                    name, emptyToNull(page.text(330, line.y() - 4, 470, line.y() + 5)), year
            ));
        }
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

    private Optional<LocalDate> parseMonthYear(String value) {
        Matcher matcher = MONTH_YEAR.matcher(value);
        if (!matcher.find()) return Optional.empty();
        try {
            return Optional.of(LocalDate.of(
                    Integer.parseInt(matcher.group(2)),
                    Integer.parseInt(matcher.group(1)),
                    1
            ));
        } catch (DateTimeException exception) {
            return Optional.empty();
        }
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
        Matcher matcher = YEAR.matcher(value);
        return matcher.find() ? Optional.of(Integer.parseInt(matcher.group())) : Optional.empty();
    }

    private String firstEmail(String value) {
        Matcher matcher = EMAIL.matcher(value.replace(" ", ""));
        return matcher.find() ? matcher.group() : "";
    }

    private String digits(String value) {
        return value == null ? "" : value.replaceAll("\\D", "");
    }

    private String emptyToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String normalize(String value) {
        return java.text.Normalizer.normalize(value, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .replace('�', ' ')
                .toUpperCase(Locale.ROOT)
                .replaceAll("\\s+", " ")
                .trim();
    }

    private record Glyph(float x, float y, float endX, String text) {
    }

    private record Line(float y, String text) {
    }

    private static final class PageText extends PDFTextStripper {
        private final List<Glyph> glyphs = new ArrayList<>();
        private String allText;

        private PageText(int page) throws IOException {
            setStartPage(page);
            setEndPage(page);
            setSortByPosition(true);
        }

        static PageText read(PDDocument document, int page) throws IOException {
            PageText result = new PageText(page);
            result.allText = result.getText(document);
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
            return lines(fromX, fromY, toX, toY).stream()
                    .map(Line::text)
                    .filter(value -> !value.isBlank())
                    .reduce((left, right) -> left + " " + right)
                    .orElse("")
                    .replaceAll("\\s+", " ")
                    .trim();
        }

        List<Line> lines(float fromX, float fromY, float toX, float toY) {
            List<Glyph> selected = glyphs.stream()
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
                StringBuilder text = new StringBuilder();
                float previousEnd = -1;
                for (Glyph glyph : group) {
                    if (previousEnd >= 0 && glyph.x() - previousEnd > 1.7f) text.append(' ');
                    text.append(glyph.text());
                    previousEnd = glyph.endX();
                }
                String value = text.toString().replaceAll("\\s+", " ").trim();
                if (!value.isBlank()) result.add(new Line(group.get(0).y(), value));
            }
            return result;
        }

        Optional<Float> xOf(String value, float fromY, float toY) {
            return xOf(value, Float.NEGATIVE_INFINITY, fromY, Float.POSITIVE_INFINITY, toY);
        }

        Optional<Float> xOf(String value, float fromX, float fromY, float toX, float toY) {
            return glyphs.stream()
                    .filter(glyph -> glyph.x() >= fromX && glyph.x() < toX)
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
    }
}
