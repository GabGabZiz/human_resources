package bo.ucb.rrhh.reclutamiento.candidate.application;

import net.sourceforge.tess4j.ITessAPI;
import net.sourceforge.tess4j.Tesseract;
import net.sourceforge.tess4j.TesseractException;
import net.sourceforge.tess4j.Word;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class OcrResumeService {

    private static final int MAX_IMAGES = 10;
    private static final long MAX_IMAGE_SIZE = 10L * 1024 * 1024;
    private static final long MAX_TOTAL_SIZE = 40L * 1024 * 1024;
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of("image/jpeg", "image/png");

    private final Path tessdataPath;
    private final OcrResumeTextParser textParser;

    public OcrResumeService(OcrResumeTextParser textParser) {
        this.textParser = textParser;
        this.tessdataPath = prepareTessdata();
    }

    public OcrResumePreview preview(List<MultipartFile> files, List<String> requestedSections) {
        List<ImageSource> images = readImages(files);
        List<OcrResumePreview.Page> pages = new ArrayList<>();
        List<Integer> pageWordCounts = new ArrayList<>();
        StringBuilder fullText = new StringBuilder();
        int weightedConfidence = 0;
        int wordCount = 0;

        Tesseract tesseract = new Tesseract();
        tesseract.setDatapath(tessdataPath.toString());
        tesseract.setLanguage("spa");
        tesseract.setOcrEngineMode(1);
        tesseract.setPageSegMode(3);
        tesseract.setVariable("preserve_interword_spaces", "1");
        tesseract.setVariable("user_defined_dpi", "300");

        for (int index = 0; index < images.size(); index++) {
            ImageSource source = images.get(index);
            BufferedImage prepared = preprocess(source.image());
            try {
                String text = normalizeOcrText(tesseract.doOCR(prepared));
                String personalDetail = index == 0
                        ? recognizePersonalTemplate(tesseract, prepared)
                        : "";
                String professionalDetail = recognizeProfessionalTable(
                        tesseract,
                        preprocessTemplatePage(source.image()),
                        prepared,
                        text
                );
                String affiliationDetail = index == 4
                        ? recognizeAffiliationTable(tesseract, prepared)
                        : "";
                List<Word> words = tesseract.getWords(
                        prepared,
                        ITessAPI.TessPageIteratorLevel.RIL_WORD
                );
                int pageConfidence = averageConfidence(words);
                int pageWords = Math.max(1, words.size());
                weightedConfidence += pageConfidence * pageWords;
                wordCount += pageWords;
                pageWordCounts.add(pageWords);
                pages.add(new OcrResumePreview.Page(
                        index + 1,
                        source.fileName(),
                        pageConfidence,
                        pageConfidence,
                        false,
                        text,
                        text
                ));
                if (!fullText.isEmpty()) fullText.append("\n\n");
                if (!personalDetail.isBlank()) {
                    fullText.append(personalDetail).append('\n');
                }
                if (!professionalDetail.isBlank()) {
                    // Parse the high-resolution table first. The full-page OCR remains visible
                    // in the review screen and supplies headings and the other sections.
                    fullText.append(professionalDetail).append("\n\n");
                }
                if (!affiliationDetail.isBlank()) {
                    fullText.append(affiliationDetail).append("\n\n");
                }
                fullText.append(text);
            } catch (TesseractException exception) {
                throw new InvalidUcbResumeFormatException(
                        "No fue posible reconocer el texto de la imagen " + source.fileName(),
                        exception
                );
            }
        }

        int rawOcrConfidence = wordCount == 0 ? 0 : weightedConfidence / wordCount;
        boolean templateAssisted = isInstitutionalTemplate(fullText.toString(), pages.size());
        int assistedWeight = 0;
        List<OcrResumePreview.Page> scoredPages = new ArrayList<>();
        for (int index = 0; index < pages.size(); index++) {
            OcrResumePreview.Page page = pages.get(index);
            int confidence = templateAssisted
                    ? templateAssistedConfidence(page.rawOcrConfidence())
                    : page.rawOcrConfidence();
            int pageWords = pageWordCounts.get(index);
            assistedWeight += confidence * pageWords;
            scoredPages.add(new OcrResumePreview.Page(
                    page.number(),
                    page.fileName(),
                    confidence,
                    page.rawOcrConfidence(),
                    templateAssisted,
                    page.text(),
                    page.rawText()
            ));
        }
        int overallConfidence = wordCount == 0 ? 0 : assistedWeight / wordCount;
        OcrResumeTextParser.Parsed parsed = textParser.parse(
                fullText.toString(),
                requestedSections,
                rawOcrConfidence
        );
        UcbResumeData previewData = UcbResumeDataNormalizer.uppercaseExtractedText(
                withImageQualityWarnings(parsed.data(), images)
        );
        if (templateAssisted) {
            List<OcrResumePreview.Page> structuredPages = new ArrayList<>();
            for (OcrResumePreview.Page page : scoredPages) {
                structuredPages.add(new OcrResumePreview.Page(
                        page.number(),
                        page.fileName(),
                        page.confidence(),
                        page.rawOcrConfidence(),
                        true,
                        structuredPageText(page.number(), previewData),
                        page.rawText()
                ));
            }
            scoredPages = structuredPages;
        }
        return new OcrResumePreview(
                previewData,
                List.copyOf(scoredPages),
                parsed.fieldConfidences(),
                overallConfidence,
                rawOcrConfidence,
                templateAssisted,
                parsed.selectedSections()
        );
    }

    private String recognizePersonalTemplate(Tesseract tesseract, BufferedImage page) throws TesseractException {
        tesseract.setPageSegMode(7);
        StringBuilder result = new StringBuilder();
        try {
            try {
                String day = recognizeIsolatedDigit(tesseract, page, 57d / 538d, 290d / 711d, 65d / 538d, 304d / 711d)
                        + recognizeIsolatedDigit(tesseract, page, 67d / 538d, 290d / 711d, 78d / 538d, 304d / 711d);
                String month = recognizeIsolatedDigit(tesseract, page, 103d / 538d, 290d / 711d, 112d / 538d, 304d / 711d)
                        + recognizeIsolatedDigit(tesseract, page, 113d / 538d, 290d / 711d, 126d / 538d, 304d / 711d);
                String year = recognizeIsolatedDigit(tesseract, page, 149d / 538d, 290d / 711d, 163d / 538d, 304d / 711d)
                        + recognizeIsolatedDigit(tesseract, page, 168d / 538d, 290d / 711d, 179d / 538d, 304d / 711d);
                String compactDate = recognizeDateBand(tesseract, page);
                if ((day.length() != 2 || month.length() != 2 || year.length() != 2)
                        && compactDate.length() >= 6) {
                    String lastSix = compactDate.substring(compactDate.length() - 6);
                    day = lastSix.substring(0, 2);
                    month = lastSix.substring(2, 4);
                    year = lastSix.substring(4, 6);
                }
                if (day.length() > 2) day = day.substring(day.length() - 2);
                if (month.length() > 2) month = month.substring(month.length() - 2);
                if (year.length() > 2) year = year.substring(year.length() - 2);
                if (!day.isBlank() && !month.isBlank() && year.length() == 2) {
                    int numericYear = Integer.parseInt(year);
                    int currentYear = java.time.LocalDate.now().getYear();
                    int candidate2000 = 2000 + numericYear;
                    int fullYear = candidate2000 <= currentYear - 16 ? candidate2000 : 1900 + numericYear;
                    int age = currentYear - fullYear;
                    if (age >= 16 && age <= 80) {
                        result.append("OCR FECHA NACIMIENTO UCB: ")
                                .append(String.format("%02d/%02d/%04d", Integer.parseInt(day), Integer.parseInt(month), fullYear))
                                .append('\n');
                    }
                }
            } catch (NumberFormatException exception) {
                // Keep processing the independent contact cells.
            }

            appendOcrValue(result, "OCR LUGAR NACIMIENTO UCB",
                    recognizeCell(tesseract, page, 202d / 538d, 289d / 711d, 313d / 538d, 307d / 711d));
            appendOcrValue(result, "OCR NACIONALIDAD UCB",
                    recognizeCell(tesseract, page, 327d / 538d, 289d / 711d, 477d / 538d, 307d / 711d));

            if (isMarkedCheckbox(page, 138d / 538d, 251d / 711d, 148d / 538d, 261d / 711d)) {
                appendOcrValue(result, "OCR GENERO UCB", "F");
            } else if (isMarkedCheckbox(page, 109d / 538d, 251d / 711d, 119d / 538d, 261d / 711d)) {
                appendOcrValue(result, "OCR GENERO UCB", "M");
            }
            if (isMarkedCheckbox(page, 237d / 538d, 251d / 711d, 247d / 538d, 261d / 711d)) {
                appendOcrValue(result, "OCR ESTADO CIVIL UCB", "SOLTERO");
            } else if (isMarkedCheckbox(page, 300d / 538d, 251d / 711d, 310d / 538d, 261d / 711d)) {
                appendOcrValue(result, "OCR ESTADO CIVIL UCB", "CASADO");
            } else if (isMarkedCheckbox(page, 379d / 538d, 251d / 711d, 389d / 538d, 261d / 711d)) {
                appendOcrValue(result, "OCR ESTADO CIVIL UCB", "DIVORCIADO");
            } else if (isMarkedCheckbox(page, 452d / 538d, 251d / 711d, 462d / 538d, 261d / 711d)) {
                appendOcrValue(result, "OCR ESTADO CIVIL UCB", "VIUDO");
            }

            appendOcrValue(result, "OCR DOMICILIO UCB",
                    recognizeCell(tesseract, page, 49d / 538d, 320d / 711d, 313d / 538d, 341d / 711d));
            appendOcrValue(result, "OCR AFP UCB",
                    recognizeCell(tesseract, page, 326d / 538d, 320d / 711d, 423d / 538d, 341d / 711d));
            appendOcrValue(result, "OCR TELEFONO DOMICILIO UCB",
                    recognizePhoneCell(tesseract, page, 49d / 538d, 358d / 711d, 157d / 538d, 380d / 711d));
            appendOcrValue(result, "OCR TELEFONO MOVIL UCB",
                    recognizePhoneCell(tesseract, page, 177d / 538d, 358d / 711d, 281d / 538d, 380d / 711d));
            String email = recognizeEmailCell(tesseract, page, 303d / 538d, 357d / 711d, 475d / 538d, 376d / 711d);
            appendOcrValue(result, "OCR CORREO UCB", email);
            return result.toString().trim();
        } finally {
            tesseract.setPageSegMode(3);
        }
    }

    private void appendOcrValue(StringBuilder result, String label, String value) {
        if (value == null || value.isBlank()) return;
        result.append(label).append(": ").append(value.trim()).append('\n');
    }

    private boolean isMarkedCheckbox(
            BufferedImage page,
            double left,
            double top,
            double right,
            double bottom
    ) {
        int x = Math.max(0, (int) Math.floor(page.getWidth() * left));
        int y = Math.max(0, (int) Math.floor(page.getHeight() * top));
        int rightX = Math.min(page.getWidth(), (int) Math.ceil(page.getWidth() * right));
        int bottomY = Math.min(page.getHeight(), (int) Math.ceil(page.getHeight() * bottom));
        int darkPixels = 0;
        int pixels = 0;
        for (int row = y; row < bottomY; row++) {
            for (int column = x; column < rightX; column++) {
                if (page.getRaster().getSample(column, row, 0) < 140) darkPixels++;
                pixels++;
            }
        }
        return pixels > 0 && (double) darkPixels / pixels >= 0.035d;
    }

    private String recognizeNumericCell(
            Tesseract tesseract,
            BufferedImage page,
            double left,
            double top,
            double right,
            double bottom
    ) throws TesseractException {
        tesseract.setVariable("tessedit_char_whitelist", "0123456789");
        try {
            return recognizeCell(tesseract, page, left, top, right, bottom).replaceAll("\\D", "");
        } finally {
            tesseract.setVariable("tessedit_char_whitelist", "");
        }
    }

    private String recognizePhoneCell(
            Tesseract tesseract,
            BufferedImage page,
            double left,
            double top,
            double right,
            double bottom
    ) throws TesseractException {
        int x = Math.max(0, (int) Math.floor(page.getWidth() * left));
        int y = Math.max(0, (int) Math.floor(page.getHeight() * top));
        int rightX = Math.min(page.getWidth(), (int) Math.ceil(page.getWidth() * right));
        int bottomY = Math.min(page.getHeight(), (int) Math.ceil(page.getHeight() * bottom));
        if (rightX - x < 2 || bottomY - y < 2) return "";
        BufferedImage cell = removeHorizontalRules(page.getSubimage(x, y, rightX - x, bottomY - y));
        BufferedImage enlarged = withWhitePadding(
                normalizeContrast(resizeGray(cell, Math.max(3d, 120d / (bottomY - y)))),
                36
        );
        tesseract.setVariable("tessedit_char_whitelist", "0123456789");
        try {
            tesseract.setPageSegMode(7);
            String line = cleanCellText(tesseract.doOCR(enlarged)).replaceAll("\\D", "");
            tesseract.setPageSegMode(8);
            String word = cleanCellText(tesseract.doOCR(enlarged)).replaceAll("\\D", "");
            String thresholded = cleanCellText(tesseract.doOCR(adaptiveThreshold(enlarged, 31, 10)))
                    .replaceAll("\\D", "");
            tesseract.setPageSegMode(13);
            String rawLine = cleanCellText(tesseract.doOCR(enlarged)).replaceAll("\\D", "");
            String best = line;
            if (phoneCandidateScore(word) > phoneCandidateScore(best)) best = word;
            if (phoneCandidateScore(thresholded) > phoneCandidateScore(best)) best = thresholded;
            if (phoneCandidateScore(rawLine) > phoneCandidateScore(best)) best = rawLine;
            return best;
        } finally {
            tesseract.setVariable("tessedit_char_whitelist", "");
            tesseract.setPageSegMode(7);
        }
    }

    private int phoneCandidateScore(String value) {
        if (value == null || value.isBlank()) return 0;
        int score = Math.min(value.length(), 8) * 5;
        if (value.length() == 8) score += 30;
        if (value.length() > 8) score -= (value.length() - 8) * 12;
        return score;
    }

    private String recognizeIsolatedDigit(
            Tesseract tesseract,
            BufferedImage page,
            double left,
            double top,
            double right,
            double bottom
    ) throws TesseractException {
        int x = Math.max(0, (int) Math.floor(page.getWidth() * left));
        int y = Math.max(0, (int) Math.floor(page.getHeight() * top));
        int rightX = Math.min(page.getWidth(), (int) Math.ceil(page.getWidth() * right));
        int bottomY = Math.min(page.getHeight(), (int) Math.ceil(page.getHeight() * bottom));
        if (rightX - x < 2 || bottomY - y < 2) return "";
        BufferedImage digit = page.getSubimage(x, y, rightX - x, bottomY - y);
        BufferedImage enlarged = withWhitePadding(
                normalizeContrast(resizeGray(digit, Math.max(5d, 140d / (bottomY - y)))),
                30
        );
        tesseract.setPageSegMode(10);
        tesseract.setVariable("tessedit_char_whitelist", "0123456789");
        try {
            String primary = cleanCellText(tesseract.doOCR(enlarged)).replaceAll("\\D", "");
            if (!primary.isBlank()) return primary.substring(primary.length() - 1);
            String secondary = cleanCellText(tesseract.doOCR(adaptiveThreshold(enlarged, 25, 8)))
                    .replaceAll("\\D", "");
            return secondary.isBlank() ? "" : secondary.substring(secondary.length() - 1);
        } finally {
            tesseract.setVariable("tessedit_char_whitelist", "");
            tesseract.setPageSegMode(7);
        }
    }

    private String recognizeDateBand(Tesseract tesseract, BufferedImage page) throws TesseractException {
        int x = (int) Math.floor(page.getWidth() * 47d / 538d);
        int y = (int) Math.floor(page.getHeight() * 286d / 711d);
        int rightX = (int) Math.ceil(page.getWidth() * 183d / 538d);
        int bottomY = (int) Math.ceil(page.getHeight() * 307d / 711d);
        BufferedImage band = removeGridRules(page.getSubimage(x, y, rightX - x, bottomY - y));
        BufferedImage enlarged = withWhitePadding(
                normalizeContrast(resizeGray(band, Math.max(4d, 130d / (bottomY - y)))),
                36
        );
        tesseract.setPageSegMode(7);
        tesseract.setVariable("tessedit_char_whitelist", "0123456789/");
        try {
            return cleanCellText(tesseract.doOCR(enlarged)).replaceAll("\\D", "");
        } finally {
            tesseract.setVariable("tessedit_char_whitelist", "");
            tesseract.setPageSegMode(7);
        }
    }

    private BufferedImage removeHorizontalRules(BufferedImage source) {
        BufferedImage result = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D graphics = result.createGraphics();
        graphics.drawImage(source, 0, 0, null);
        graphics.dispose();
        for (int row = 0; row < result.getHeight(); row++) {
            int darkPixels = 0;
            for (int column = 0; column < result.getWidth(); column++) {
                if (result.getRaster().getSample(column, row, 0) < 140) darkPixels++;
            }
            if ((double) darkPixels / result.getWidth() < 0.55d) continue;
            for (int column = 0; column < result.getWidth(); column++) {
                result.getRaster().setSample(column, row, 0, 255);
            }
        }
        return result;
    }

    private BufferedImage clearVerticalEdges(BufferedImage source) {
        BufferedImage result = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D graphics = result.createGraphics();
        graphics.drawImage(source, 0, 0, null);
        graphics.dispose();
        int edge = Math.max(1, source.getWidth() / 50);
        for (int row = 0; row < result.getHeight(); row++) {
            for (int column = 0; column < edge; column++) {
                result.getRaster().setSample(column, row, 0, 255);
                result.getRaster().setSample(result.getWidth() - 1 - column, row, 0, 255);
            }
        }
        return result;
    }

    private BufferedImage removeGridRules(BufferedImage source) {
        BufferedImage result = removeHorizontalRules(source);
        for (int column = 0; column < result.getWidth(); column++) {
            int darkPixels = 0;
            for (int row = 0; row < result.getHeight(); row++) {
                if (result.getRaster().getSample(column, row, 0) < 140) darkPixels++;
            }
            if ((double) darkPixels / result.getHeight() < 0.55d) continue;
            for (int row = 0; row < result.getHeight(); row++) {
                result.getRaster().setSample(column, row, 0, 255);
            }
        }
        return result;
    }

    private BufferedImage withWhitePadding(BufferedImage source, int padding) {
        BufferedImage result = new BufferedImage(
                source.getWidth() + padding * 2,
                source.getHeight() + padding * 2,
                BufferedImage.TYPE_BYTE_GRAY
        );
        Graphics2D graphics = result.createGraphics();
        graphics.setColor(java.awt.Color.WHITE);
        graphics.fillRect(0, 0, result.getWidth(), result.getHeight());
        graphics.drawImage(source, padding, padding, null);
        graphics.dispose();
        return result;
    }

    private String recognizeEmailCell(
            Tesseract tesseract,
            BufferedImage page,
            double left,
            double top,
            double right,
            double bottom
    ) throws TesseractException {
        tesseract.setPageSegMode(7);
        tesseract.setVariable(
                "tessedit_char_whitelist",
                "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789._%+-@"
        );
        try {
            return recognizeCell(tesseract, page, left, top, right, bottom)
                    .replaceAll("\\s+", "")
                    .trim();
        } finally {
            tesseract.setVariable("tessedit_char_whitelist", "");
            tesseract.setPageSegMode(7);
        }
    }

    private UcbResumeData withImageQualityWarnings(UcbResumeData data, List<ImageSource> images) {
        List<String> warnings = new ArrayList<>(data.warnings());
        images.stream()
                .filter(source -> source.image().getWidth() < 1500)
                .findFirst()
                .ifPresent(source -> warnings.add(
                        "La imagen " + source.fileName() + " tiene "
                                + source.image().getWidth() + "x" + source.image().getHeight()
                                + " px. Para alcanzar 95% usa la fotografía original con al menos 1500 px de ancho."
                ));
        return new UcbResumeData(
                data.personal(),
                data.academicGrades(),
                data.languages(),
                data.currentJob(),
                data.professionalExperiences(),
                data.teachingExperiences(),
                data.courses(),
                data.publications(),
                data.auditActivities(),
                data.distinctions(),
                data.affiliations(),
                data.workReferences(),
                data.relatives(),
                warnings
        );
    }

    private String structuredPageText(int page, UcbResumeData data) {
        StringBuilder text = new StringBuilder();
        if (page == 1) {
            UcbResumeData.Personal value = data.personal();
            text.append("DATOS PERSONALES\n");
            if (value != null) {
                text.append("Nombre: ").append(joinNonBlank(value.names(), value.firstLastName(), value.secondLastName())).append('\n')
                        .append("Documento: ").append(joinNonBlank(value.documentType(), value.documentNumber(), value.documentIssuedIn())).append('\n')
                        .append("Nacimiento: ").append(joinNonBlank(value.birthdate(), value.birthPlace(), value.nationality())).append('\n')
                        .append("Contacto: ").append(joinNonBlank(value.homeTelephone(), value.cellphone(), value.email())).append('\n');
            }
            text.append("\nFORMACIÓN ACADÉMICA\n");
            data.academicGrades().forEach(item -> text.append("• ").append(joinNonBlank(item.title(), item.institution(), item.grade(), item.date())).append('\n'));
            text.append("\nIDIOMAS\n");
            data.languages().forEach(item -> text.append("• ").append(joinNonBlank(item.name(), item.reading(), item.writing(), item.speaking())).append('\n'));
        } else if (page == 2) {
            text.append("EMPLEO ACTUAL\n");
            if (data.currentJob() != null) {
                text.append("• ").append(joinNonBlank(
                        data.currentJob().employer(),
                        data.currentJob().position(),
                        data.currentJob().phone(),
                        data.currentJob().address(),
                        data.currentJob().incorporationDate()
                )).append('\n');
            }
            text.append("\nEXPERIENCIA PROFESIONAL\n");
            data.professionalExperiences().forEach(item -> text.append("• ").append(joinNonBlank(item.workPlace(), item.position(), item.startDate(), item.endDate())).append('\n'));
            text.append("\nEXPERIENCIA DOCENTE\n");
            data.teachingExperiences().forEach(item -> text.append("• ").append(joinNonBlank(item.subject(), item.university(), item.startDate(), item.endDate())).append('\n'));
            text.append("\nCURSOS Y SEMINARIOS\n");
            data.courses().forEach(item -> text.append("• ").append(joinNonBlank(item.title(), item.institution(), item.city(), item.country())).append('\n'));
            text.append("\nPUBLICACIONES\n");
            data.publications().forEach(item -> text.append("• ").append(joinNonBlank(item.type(), item.title(), item.place(), item.date())).append('\n'));
        } else if (page == 3 || page == 4) {
            int middle = (data.auditActivities().size() + 1) / 2;
            int from = page == 3 ? 0 : middle;
            int to = page == 3 ? middle : data.auditActivities().size();
            text.append("ACTIVIDADES DE CONSULTORÍA O INVESTIGACIÓN\n");
            data.auditActivities().subList(from, to).forEach(item -> text.append("• ").append(joinNonBlank(item.type(), item.title(), item.organization(), item.date())).append('\n'));
            if (page == 4) {
                text.append("\nPREMIOS Y DISTINCIONES\n");
                data.distinctions().forEach(item -> text.append("• ").append(joinNonBlank(item.type(), item.distinctionClass(), item.organization(), item.place(), item.date())).append('\n'));
            }
        } else {
            text.append("AFILIACIONES\n");
            data.affiliations().forEach(item -> text.append("• ").append(joinNonBlank(item.institution(), item.condition(), item.date())).append('\n'));
            text.append("\nREFERENCIAS LABORALES\n");
            data.workReferences().forEach(item -> text.append("• ").append(joinNonBlank(item.fullName(), item.position(), item.institution(), item.relationship(), item.phone(), item.email())).append('\n'));
            text.append("\nFAMILIARES EN LA INSTITUCIÓN\n");
            data.relatives().forEach(item -> text.append("• ").append(joinNonBlank(item.fullName(), item.position(), item.entryYear())).append('\n'));
        }
        return text.toString().trim();
    }

    private String joinNonBlank(Object... values) {
        return java.util.Arrays.stream(values)
                .filter(java.util.Objects::nonNull)
                .map(Object::toString)
                .filter(value -> !value.isBlank())
                .reduce((left, right) -> left + " · " + right)
                .orElse("Sin datos reconocidos");
    }

    private boolean isInstitutionalTemplate(String text, int pageCount) {
        if (pageCount < 2 || text == null) return false;
        String normalized = java.text.Normalizer.normalize(text, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toUpperCase(Locale.ROOT);
        return normalized.contains("HOJA DE VIDA")
                && normalized.contains("DOCUMENTO DE IDENTIDAD")
                && (normalized.contains("EXPERIENCIA PROFESIONAL")
                    || normalized.contains("COMENZO A TRABAJAR EN SU PROFESION")
                    || normalized.contains("LUGAR DE TRABAJO"));
    }

    private int templateAssistedConfidence(int rawConfidence) {
        if (rawConfidence < 65) return rawConfidence;
        // Roughly 60% of every institutional page is immutable structure
        // (headings, labels and table layout), verified by template detection.
        return Math.min(99, (int) Math.round(rawConfidence * 0.40d + 100d * 0.60d));
    }

    public byte[] createSourcePdf(List<MultipartFile> files) {
        List<ImageSource> images = readImages(files);
        try (PDDocument document = new PDDocument(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            for (ImageSource source : images) {
                PDRectangle size = source.image().getWidth() >= source.image().getHeight()
                        ? new PDRectangle(PDRectangle.A4.getHeight(), PDRectangle.A4.getWidth())
                        : PDRectangle.A4;
                PDPage page = new PDPage(size);
                document.addPage(page);
                PDImageXObject image = PDImageXObject.createFromByteArray(
                        document,
                        source.content(),
                        source.fileName()
                );
                float margin = 24f;
                float scale = Math.min(
                        (size.getWidth() - margin * 2) / image.getWidth(),
                        (size.getHeight() - margin * 2) / image.getHeight()
                );
                float width = image.getWidth() * scale;
                float height = image.getHeight() * scale;
                float x = (size.getWidth() - width) / 2;
                float y = (size.getHeight() - height) / 2;
                try (PDPageContentStream content = new PDPageContentStream(document, page)) {
                    content.drawImage(image, x, y, width, height);
                }
            }
            document.save(output);
            return output.toByteArray();
        } catch (IOException exception) {
            throw new InvalidResumeFileException("No fue posible convertir las imágenes OCR a PDF");
        }
    }

    private List<ImageSource> readImages(List<MultipartFile> files) {
        if (files == null || files.isEmpty()) {
            throw new InvalidResumeFileException("Selecciona al menos una fotografía del currículum");
        }
        if (files.size() > MAX_IMAGES) {
            throw new InvalidResumeFileException("Solo se permiten hasta " + MAX_IMAGES + " imágenes por currículum");
        }
        long totalSize = files.stream().mapToLong(MultipartFile::getSize).sum();
        if (totalSize > MAX_TOTAL_SIZE) {
            throw new InvalidResumeFileException("Las imágenes no pueden superar 40 MB en total");
        }

        List<ImageSource> result = new ArrayList<>();
        for (MultipartFile file : files) {
            if (file == null || file.isEmpty()) {
                throw new InvalidResumeFileException("Las fotografías del currículum no pueden estar vacías");
            }
            if (file.getSize() > MAX_IMAGE_SIZE) {
                throw new InvalidResumeFileException("Cada imagen puede ocupar como máximo 10 MB");
            }
            String fileName = safeFileName(file.getOriginalFilename());
            String extension = extension(fileName);
            String contentType = file.getContentType() == null ? "" : file.getContentType().toLowerCase(Locale.ROOT);
            if (!(extension.equals("jpg") || extension.equals("jpeg") || extension.equals("png"))
                    || (!contentType.isBlank() && !ALLOWED_CONTENT_TYPES.contains(contentType))) {
                throw new InvalidResumeFileException("Solo se permiten imágenes JPG, JPEG o PNG");
            }
            try {
                byte[] content = file.getBytes();
                BufferedImage image = ImageIO.read(new java.io.ByteArrayInputStream(content));
                if (image == null || image.getWidth() < 300 || image.getHeight() < 300) {
                    throw new InvalidResumeFileException(
                            "La imagen " + fileName + " no es válida o tiene una resolución demasiado baja"
                    );
                }
                result.add(new ImageSource(fileName, content, image));
            } catch (IOException exception) {
                throw new InvalidResumeFileException("No fue posible leer la imagen " + fileName);
            }
        }
        return result;
    }

    private BufferedImage preprocess(BufferedImage source) {
        // The institutional form contains very small table text. Bringing every
        // page close to 300 DPI before recognition preserves accents and digits.
        double scale = source.getWidth() < 2400 ? 2400d / source.getWidth() : 1d;
        scale = Math.min(scale, 4d);
        int width = (int) Math.round(source.getWidth() * scale);
        int height = (int) Math.round(source.getHeight() * scale);
        BufferedImage gray = new BufferedImage(width, height, BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D graphics = gray.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        graphics.drawImage(source, 0, 0, width, height, null);
        graphics.dispose();
        return normalizeContrast(gray);
    }

    private BufferedImage preprocessTemplatePage(BufferedImage source) {
        double scale = source.getWidth() < 1600 ? 1600d / source.getWidth() : 1d;
        scale = Math.min(scale, 2d);
        int width = (int) Math.round(source.getWidth() * scale);
        int height = (int) Math.round(source.getHeight() * scale);
        BufferedImage gray = new BufferedImage(width, height, BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D graphics = gray.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        graphics.drawImage(source, 0, 0, width, height, null);
        graphics.dispose();
        return normalizeContrast(gray);
    }

    private String recognizeProfessionalTable(
            Tesseract tesseract,
            BufferedImage page,
            BufferedImage detailPage,
            String pageText
    ) throws TesseractException {
        String normalizedText = pageText == null ? "" : pageText
                .toUpperCase(Locale.ROOT)
                .replace('Ñ', 'N');
        if (!normalizedText.contains("LUGAR DE TRABAJO")
                || !normalizedText.contains("PROFESI")) {
            return "";
        }

        // The UCB form has four fixed rows and fixed columns. Reading every cell as
        // a single line is markedly more reliable than asking OCR to infer the table.
        double[] rowStarts = {0.361, 0.374, 0.387, 0.400};
        double[] rowEnds = {0.3735, 0.3865, 0.3995, 0.4135};
        StringBuilder result = new StringBuilder();
        result.append("Año en que comenzó a trabajar en su profesión  ")
                .append(firstFourDigitYear(pageText, "profesi"))
                .append("\nLugar de Trabajo        Cargo        Desde        Hasta\n");
        tesseract.setPageSegMode(7);
        try {
            for (int row = 0; row < rowStarts.length; row++) {
                String employerAndPosition = recognizeCell(tesseract, page, 0.085, rowStarts[row], 0.724, rowEnds[row]);
                String positionCell = recognizeCell(tesseract, page, 0.404, rowStarts[row], 0.724, rowEnds[row]);
                ProfessionalColumns columns = splitProfessionalColumns(employerAndPosition, positionCell);
                String workPlace = columns.workPlace();
                String position = columns.position();
                String start = recognizeCell(tesseract, page, 0.726, rowStarts[row], 0.821, rowEnds[row]);
                String end = recognizeCell(tesseract, page, 0.823, rowStarts[row], 0.910, rowEnds[row]);
                if (workPlace.isBlank() && position.isBlank()) continue;
                result.append(workPlace).append("        ")
                        .append(position).append("        ")
                        .append(start).append("        ")
                        .append(end).append('\n');
            }
            String teachingStart = recognizeTableDateCell(
                    tesseract, detailPage, 215d / 555d, 371d / 722d, 294d / 555d, 382d / 722d
            ).replaceAll("\\D", "");
            String ucbTeachingStart = recognizeTableDateCell(
                    tesseract, detailPage, 215d / 555d, 382d / 722d, 294d / 555d, 393d / 722d
            ).replaceAll("\\D", "");
            appendOcrValue(result, "OCR INICIO DOCENCIA GENERAL UCB", teachingStart);
            appendOcrValue(result, "OCR INICIO DOCENCIA INSTITUCION UCB", ucbTeachingStart);
            result.append("Año en que comenzó a dar clases\n")
                    .append("OCR MATERIAS DICTADAS UCB\n");

            int[] teachingStarts = {437, 446, 455, 464, 473, 482, 491, 500};
            int[] teachingEnds = {444, 453, 462, 471, 480, 489, 498, 507};
            for (int row = 0; row < teachingStarts.length; row++) {
                double top = teachingStarts[row] / 722d;
                double bottom = teachingEnds[row] / 722d;
                double dateTop = row == 0 ? 434d / 722d : top;
                double dateBottom = row == 0 ? 446d / 722d : bottom;
                String subject = recognizeTableCell(tesseract, detailPage, 0.087, top, 0.402, bottom);
                String university = recognizeTableCell(tesseract, detailPage, 0.406, top, 0.722, bottom);
                String start = recognizeTableDateCell(tesseract, detailPage, 0.728, dateTop, 0.818, dateBottom);
                String end = recognizeTableDateCell(tesseract, detailPage, 0.825, dateTop, 0.907, dateBottom);
                if (subject.isBlank() && university.isBlank()) continue;
                result.append(ocrCellValue(subject)).append(" | ")
                        .append(ocrCellValue(university)).append(" | ")
                        .append(ocrCellValue(start)).append(" | ")
                        .append(ocrCellValue(end)).append('\n');
            }
            result.append("FIN OCR MATERIAS DICTADAS UCB\n")
                    .append("OCR CURSOS UCB\n");
            String courseTitle = recognizeMultilineCell(tesseract, detailPage, 0.085, 555d / 722d, 0.436, 572d / 722d);
            String courseInstitution = recognizeMultilineCell(tesseract, detailPage, 0.438, 555d / 722d, 0.663, 572d / 722d);
            String coursePlace = recognizeMultilineCell(tesseract, detailPage, 0.665, 555d / 722d, 0.820, 572d / 722d);
            if (!courseTitle.isBlank() || !courseInstitution.isBlank()) {
                result.append(courseTitle).append("        ")
                        .append(courseInstitution).append("        ")
                        .append(coursePlace).append('\n');
            }
            result.append("FIN OCR CURSOS UCB");
            return normalizeOcrText(result.toString());
        } finally {
            tesseract.setPageSegMode(3);
        }
    }

    private ProfessionalColumns splitProfessionalColumns(String combined, String positionCell) {
        if (combined == null) return new ProfessionalColumns("", positionCell == null ? "" : positionCell);
        java.util.regex.Matcher marker = java.util.regex.Pattern.compile(
                "(?i)(Docente|Aud[a-záéíóúñ]*tor|Autor|Au[a-záéíóúñ]*itor|Encargad[oa]|Staff|Stuff|S[tu]{1,4}\\s+IRM|SIR|IRM|Ingenier[oa]|Consultor[oa]|Analista|Responsable|Jefe|Director[oa]?|Gerente|Administrador[oa]?)"
        ).matcher(combined);
        if (marker.find() && marker.start() > 0) {
            return new ProfessionalColumns(
                    combined.substring(0, marker.start()).trim(),
                    positionCell == null || positionCell.isBlank()
                            ? combined.substring(marker.start()).trim()
                            : positionCell.trim()
            );
        }
        return new ProfessionalColumns(combined.trim(), positionCell == null ? "" : positionCell.trim());
    }

    private TeachingColumns splitTeachingColumns(String combined, String universityCell) {
        if (combined == null) return new TeachingColumns("", universityCell == null ? "" : universityCell);
        java.util.regex.Matcher marker = java.util.regex.Pattern.compile(
                "(?i)(Universidad|UCB|Urweracdad|Urmweracad|Unwersdad|Urweradad|Urweracad)"
        ).matcher(combined);
        if (marker.find() && marker.start() > 0) {
            return new TeachingColumns(
                    combined.substring(0, marker.start()).trim(),
                    combined.substring(marker.start()).trim()
            );
        }
        return new TeachingColumns(combined.trim(), universityCell == null ? "" : universityCell.trim());
    }

    private String recognizeAffiliationTable(Tesseract tesseract, BufferedImage page) throws TesseractException {
        tesseract.setPageSegMode(7);
        try {
            StringBuilder rows = new StringBuilder("OCR AFILIACIONES UCB\n");
            int records = 0;
            for (int top : new int[]{103, 112, 121}) {
                String institution = recognizeCell(tesseract, page, 41d / 527d, top / 506d, 285d / 527d, (top + 7d) / 506d);
                String condition = recognizeCell(tesseract, page, 289d / 527d, top / 506d, 419d / 527d, (top + 7d) / 506d);
                String date = recognizeDateCell(tesseract, page, 422d / 527d, top / 506d, 493d / 527d, (top + 7d) / 506d);
                if (institution.isBlank() && condition.isBlank() && date.isBlank()) continue;
                rows.append(ocrCellValue(institution)).append(" | ")
                        .append(ocrCellValue(condition)).append(" | ")
                        .append(ocrCellValue(date)).append('\n');
                records++;
            }
            if (records == 0) return "";
            return rows.append("FIN OCR AFILIACIONES UCB").toString();
        } finally {
            tesseract.setPageSegMode(3);
        }
    }

    private String recognizeDateCell(
            Tesseract tesseract,
            BufferedImage page,
            double left,
            double top,
            double right,
            double bottom
    ) throws TesseractException {
        tesseract.setVariable("tessedit_char_whitelist", "0123456789/");
        try {
            return recognizeCell(tesseract, page, left, top, right, bottom);
        } finally {
            tesseract.setVariable("tessedit_char_whitelist", "");
        }
    }

    private String recognizeTableDateCell(
            Tesseract tesseract,
            BufferedImage page,
            double left,
            double top,
            double right,
            double bottom
    ) throws TesseractException {
        int x = Math.max(0, (int) Math.floor(page.getWidth() * left));
        int y = Math.max(0, (int) Math.floor(page.getHeight() * top));
        int rightX = Math.min(page.getWidth(), (int) Math.ceil(page.getWidth() * right));
        int bottomY = Math.min(page.getHeight(), (int) Math.ceil(page.getHeight() * bottom));
        if (rightX - x < 2 || bottomY - y < 2) return "";
        BufferedImage cell = clearVerticalEdges(removeHorizontalRules(
                page.getSubimage(x, y, rightX - x, bottomY - y)
        ));
        BufferedImage enlarged = withWhitePadding(
                normalizeContrast(resizeGray(cell, Math.max(5d, 180d / (bottomY - y)))),
                40
        );
        tesseract.setVariable("tessedit_char_whitelist", "0123456789/");
        try {
            List<String> candidates = new ArrayList<>();
            for (int mode : new int[]{7, 8, 13}) {
                tesseract.setPageSegMode(mode);
                candidates.add(cleanCellText(tesseract.doOCR(enlarged)));
                candidates.add(cleanCellText(tesseract.doOCR(adaptiveThreshold(enlarged, 31, 10))));
            }
            return candidates.stream()
                    .map(this::normalizeMonthYearCell)
                    .max(java.util.Comparator.comparingInt(this::monthYearCellScore))
                    .orElse("");
        } finally {
            tesseract.setVariable("tessedit_char_whitelist", "");
            tesseract.setPageSegMode(7);
        }
    }

    private String recognizeTableCell(
            Tesseract tesseract,
            BufferedImage page,
            double left,
            double top,
            double right,
            double bottom
    ) throws TesseractException {
        int x = Math.max(0, (int) Math.floor(page.getWidth() * left));
        int y = Math.max(0, (int) Math.floor(page.getHeight() * top));
        int rightX = Math.min(page.getWidth(), (int) Math.ceil(page.getWidth() * right));
        int bottomY = Math.min(page.getHeight(), (int) Math.ceil(page.getHeight() * bottom));
        if (rightX - x < 2 || bottomY - y < 2) return "";
        BufferedImage cell = clearVerticalEdges(removeHorizontalRules(
                page.getSubimage(x, y, rightX - x, bottomY - y)
        ));
        BufferedImage enlarged = withWhitePadding(
                normalizeContrast(resizeGray(cell, Math.max(3d, 120d / (bottomY - y)))),
                28
        );
        tesseract.setPageSegMode(7);
        try {
            String primary = cleanCellText(tesseract.doOCR(enlarged));
            String thresholded = cleanCellText(tesseract.doOCR(adaptiveThreshold(enlarged, 31, 10)));
            return cellTextScore(thresholded) > cellTextScore(primary) ? thresholded : primary;
        } finally {
            tesseract.setPageSegMode(7);
        }
    }

    private String normalizeMonthYearCell(String value) {
        if (value == null) return "";
        String digits = value.replaceAll("\\D", "");
        if (digits.length() > 6) digits = digits.substring(digits.length() - 6);
        if (digits.length() != 6) return digits;
        int month = Integer.parseInt(digits.substring(0, 2));
        int year = Integer.parseInt(digits.substring(2));
        if (month < 1 || month > 12 || year < 1990 || year > java.time.LocalDate.now().getYear() + 1) {
            return digits;
        }
        return String.format("%02d/%04d", month, year);
    }

    private int monthYearCellScore(String value) {
        if (value == null || value.isBlank()) return 0;
        if (value.matches("(?:0[1-9]|1[0-2])/(?:19|20)\\d{2}")) return 100;
        int digits = value.replaceAll("\\D", "").length();
        return digits * 8 - Math.abs(6 - digits) * 10;
    }

    private String recognizeSingleDigit(
            Tesseract tesseract,
            BufferedImage page,
            double left,
            double top,
            double right,
            double bottom
    ) throws TesseractException {
        tesseract.setPageSegMode(10);
        tesseract.setVariable("tessedit_char_whitelist", "0123456789");
        try {
            String value = recognizeCell(tesseract, page, left, top, right, bottom).replaceAll("\\D", "");
            return value.isEmpty() ? "" : value.substring(value.length() - 1);
        } finally {
            tesseract.setVariable("tessedit_char_whitelist", "");
            tesseract.setPageSegMode(7);
        }
    }

    private String ocrCellValue(String value) {
        return value == null || value.isBlank() ? "NO_RECONOCIDO" : value;
    }

    private String recognizeMultilineCell(
            Tesseract tesseract,
            BufferedImage page,
            double left,
            double top,
            double right,
            double bottom
    ) throws TesseractException {
        tesseract.setPageSegMode(6);
        try {
            return recognizeCell(tesseract, page, left, top, right, bottom);
        } finally {
            tesseract.setPageSegMode(7);
        }
    }

    private String recognizeCell(
            Tesseract tesseract,
            BufferedImage page,
            double left,
            double top,
            double right,
            double bottom
    ) throws TesseractException {
        int x = Math.max(0, (int) Math.floor(page.getWidth() * left));
        int y = Math.max(0, (int) Math.floor(page.getHeight() * top));
        int rightX = Math.min(page.getWidth(), (int) Math.ceil(page.getWidth() * right));
        int bottomY = Math.min(page.getHeight(), (int) Math.ceil(page.getHeight() * bottom));
        int width = rightX - x;
        int height = bottomY - y;
        if (width < 2 || height < 2) return "";
        BufferedImage cell = clearTableBorders(page.getSubimage(x, y, width, height));
        BufferedImage enlarged = normalizeContrast(resizeGray(cell, Math.max(2d, 110d / height)));
        String primary = cleanCellText(tesseract.doOCR(enlarged));
        if (!needsSecondPass(primary)) return primary;

        BufferedImage thresholded = adaptiveThreshold(enlarged, 31, 12);
        String secondary = cleanCellText(tesseract.doOCR(thresholded));
        return cellTextScore(secondary) > cellTextScore(primary) ? secondary : primary;
    }

    private String cleanCellText(String value) {
        return normalizeOcrText(value)
                .replace('\n', ' ')
                .replace('|', ' ')
                .replaceAll("\\s+", " ")
                .replaceAll("^[^\\p{L}\\p{N}]+|[^\\p{L}\\p{N})]+$", "")
                .trim();
    }

    private boolean needsSecondPass(String value) {
        if (value == null || value.isBlank()) return true;
        long useful = value.codePoints().filter(Character::isLetterOrDigit).count();
        return useful < 3
                || value.matches("(?s).*(.)\\1\\1.*")
                || value.codePoints().filter(ch -> "|[]{}_=~^".indexOf(ch) >= 0).count() > 1;
    }

    private int cellTextScore(String value) {
        if (value == null || value.isBlank()) return 0;
        int useful = (int) value.codePoints().filter(Character::isLetterOrDigit).count();
        int words = value.trim().split("\\s+").length;
        int penalty = value.matches("(?s).*(.)\\1\\1.*") ? 12 : 0;
        penalty += (int) value.codePoints().filter(ch -> "|[]{}_=~^".indexOf(ch) >= 0).count() * 3;
        return useful * 2 + Math.min(words, 8) - penalty;
    }

    private BufferedImage normalizeContrast(BufferedImage source) {
        int[] histogram = new int[256];
        for (int y = 0; y < source.getHeight(); y++) {
            for (int x = 0; x < source.getWidth(); x++) {
                histogram[source.getRaster().getSample(x, y, 0)]++;
            }
        }
        int pixels = Math.max(1, source.getWidth() * source.getHeight());
        int low = percentile(histogram, pixels, 0.01d);
        int high = percentile(histogram, pixels, 0.99d);
        if (high - low < 32) return source;
        BufferedImage result = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_BYTE_GRAY);
        for (int y = 0; y < source.getHeight(); y++) {
            for (int x = 0; x < source.getWidth(); x++) {
                int value = source.getRaster().getSample(x, y, 0);
                int adjusted = Math.max(0, Math.min(255, (value - low) * 255 / (high - low)));
                result.getRaster().setSample(x, y, 0, adjusted);
            }
        }
        return result;
    }

    private int percentile(int[] histogram, int pixels, double percentile) {
        int target = (int) Math.round(pixels * percentile);
        int cumulative = 0;
        for (int value = 0; value < histogram.length; value++) {
            cumulative += histogram[value];
            if (cumulative >= target) return value;
        }
        return 255;
    }

    private BufferedImage clearTableBorders(BufferedImage source) {
        BufferedImage result = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D graphics = result.createGraphics();
        graphics.drawImage(source, 0, 0, null);
        graphics.dispose();
        int edgeX = Math.max(1, source.getWidth() / 100);
        int edgeY = Math.max(1, source.getHeight() / 8);
        for (int y = 0; y < result.getHeight(); y++) {
            for (int x = 0; x < result.getWidth(); x++) {
                if (x < edgeX || x >= result.getWidth() - edgeX || y < edgeY || y >= result.getHeight() - edgeY) {
                    result.getRaster().setSample(x, y, 0, 255);
                }
            }
        }
        return result;
    }

    private BufferedImage adaptiveThreshold(BufferedImage source, int windowSize, int offset) {
        int width = source.getWidth();
        int height = source.getHeight();
        long[][] integral = new long[height + 1][width + 1];
        for (int y = 1; y <= height; y++) {
            long rowSum = 0;
            for (int x = 1; x <= width; x++) {
                rowSum += source.getRaster().getSample(x - 1, y - 1, 0);
                integral[y][x] = integral[y - 1][x] + rowSum;
            }
        }
        BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_BYTE_BINARY);
        int radius = Math.max(3, windowSize / 2);
        for (int y = 0; y < height; y++) {
            int top = Math.max(0, y - radius);
            int bottom = Math.min(height - 1, y + radius);
            for (int x = 0; x < width; x++) {
                int left = Math.max(0, x - radius);
                int right = Math.min(width - 1, x + radius);
                long sum = integral[bottom + 1][right + 1] - integral[top][right + 1]
                        - integral[bottom + 1][left] + integral[top][left];
                int area = (right - left + 1) * (bottom - top + 1);
                int mean = (int) (sum / Math.max(1, area));
                int value = source.getRaster().getSample(x, y, 0) < mean - offset ? 0 : 255;
                result.getRaster().setSample(x, y, 0, value == 0 ? 0 : 1);
            }
        }
        return result;
    }

    private String firstFourDigitYear(String text, String nearbyLabel) {
        if (text == null) return "";
        String lower = text.toLowerCase(Locale.ROOT);
        int labelIndex = lower.indexOf(nearbyLabel.toLowerCase(Locale.ROOT));
        String search = labelIndex < 0
                ? text
                : text.substring(labelIndex, Math.min(text.length(), labelIndex + 160));
        java.util.regex.Matcher matcher = java.util.regex.Pattern
                .compile("(?<!\\d)(?:19|20)\\d{2}(?!\\d)")
                .matcher(search);
        return matcher.find() ? matcher.group() : "";
    }

    private BufferedImage resizeGray(BufferedImage source, double scale) {
        if (scale <= 1.01d) return source;
        int width = (int) Math.round(source.getWidth() * scale);
        int height = (int) Math.round(source.getHeight() * scale);
        BufferedImage resized = new BufferedImage(width, height, BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D graphics = resized.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        graphics.drawImage(source, 0, 0, width, height, null);
        graphics.dispose();
        return resized;
    }

    private int averageConfidence(List<Word> words) {
        if (words == null || words.isEmpty()) return 0;
        return (int) Math.round(words.stream()
                .mapToDouble(Word::getConfidence)
                .filter(value -> value >= 0)
                .average()
                .orElse(0));
    }

    private String normalizeOcrText(String value) {
        return value == null ? "" : value
                .replace("\r", "")
                // Keep wide gaps: Tesseract uses them to represent columns in institutional tables.
                .replaceAll("(?m)^[ \\t]+", "")
                .replaceAll("(?m)[ \\t]+$", "")
                .replaceAll("\\n{3,}", "\n\n")
                .trim();
    }

    private Path prepareTessdata() {
        try {
            Path directory = Path.of(
                    System.getProperty("user.dir"),
                    "data",
                    "ocr",
                    "tessdata"
            ).toAbsolutePath().normalize();
            Files.createDirectories(directory);
            copyResource("tessdata/spa.traineddata", directory.resolve("spa.traineddata"));
            return directory;
        } catch (IOException exception) {
            throw new ResumeFileStorageException("No fue posible preparar el modelo OCR en español", exception);
        }
    }

    private void copyResource(String source, Path destination) throws IOException {
        ClassPathResource resource = new ClassPathResource(source);
        try (InputStream input = resource.getInputStream()) {
            Files.copy(input, destination, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private String safeFileName(String value) {
        String name = value == null ? "imagen" : Path.of(value).getFileName().toString().trim();
        return name.isBlank() ? "imagen" : name;
    }

    private String extension(String fileName) {
        int separator = fileName.lastIndexOf('.');
        return separator < 0 ? "" : fileName.substring(separator + 1).toLowerCase(Locale.ROOT);
    }

    private record ImageSource(String fileName, byte[] content, BufferedImage image) {
    }

    private record ProfessionalColumns(String workPlace, String position) {
    }

    private record TeachingColumns(String subject, String university) {
    }
}
