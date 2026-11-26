package bo.ucb.rrhh.reclutamiento.recruitment.application;

import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.TrioItemResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.TrioObservationResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.TrioResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.TrioSummaryResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.TrioStatus;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.stereotype.Component;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Component
public class TrioPdfGenerator {

    private static final Color PURPLE = new Color(67, 31, 141);
    private static final Color LIGHT_PURPLE = new Color(244, 239, 252);
    private static final Color DARK = new Color(31, 41, 55);
    private static final Color MUTED = new Color(100, 116, 139);
    private static final Color BORDER = new Color(226, 232, 240);
    private static final Color WHITE = Color.WHITE;
    private static final float MARGIN = 48;
    private static final float CONTENT_WIDTH = PDRectangle.A4.getWidth() - 2 * MARGIN;
    private static final float PAGE_BOTTOM = 52;
    private static final ZoneId LA_PAZ = ZoneId.of("America/La_Paz");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter
            .ofPattern("dd/MM/yyyy HH:mm", new Locale("es", "BO"));
    private static final PDType1Font REGULAR = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
    private static final PDType1Font BOLD = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);

    public byte[] generate(TrioResponse trio, TrioSummaryResponse summary) {
        try (PDDocument document = new PDDocument(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            PdfWriter writer = new PdfWriter(document, trio, summary);
            writer.write();
            writer.closeContent();
            addFooters(document);
            document.save(output);
            return output.toByteArray();
        } catch (IOException exception) {
            throw new IllegalStateException("No fue posible generar el PDF de la terna", exception);
        }
    }

    private void addFooters(PDDocument document) throws IOException {
        int totalPages = document.getNumberOfPages();
        for (int index = 0; index < totalPages; index++) {
            PDPage page = document.getPage(index);
            try (PDPageContentStream content = new PDPageContentStream(
                    document, page, PDPageContentStream.AppendMode.APPEND, true, true
            )) {
                content.setStrokingColor(BORDER);
                content.moveTo(MARGIN, 39);
                content.lineTo(PDRectangle.A4.getWidth() - MARGIN, 39);
                content.stroke();
                drawText(content, REGULAR, 8, MUTED, MARGIN, 25,
                        "Sistema de Reclutamiento UCB - Documento generado automáticamente");
                String pageNumber = "Página " + (index + 1) + " de " + totalPages;
                float width = textWidth(REGULAR, 8, pageNumber);
                drawText(content, REGULAR, 8, MUTED,
                        PDRectangle.A4.getWidth() - MARGIN - width, 25, pageNumber);
            }
        }
    }

    private static final class PdfWriter {
        private final PDDocument document;
        private final TrioResponse trio;
        private final TrioSummaryResponse summary;
        private PDPageContentStream content;
        private float y;

        private PdfWriter(PDDocument document, TrioResponse trio, TrioSummaryResponse summary) {
            this.document = document;
            this.trio = trio;
            this.summary = summary;
        }

        private void write() throws IOException {
            newPage();
            title("Informe de terna");
            paragraph("Documento de respaldo para la revisión y decisión del comité de selección.", 10, MUTED);
            y -= 5;
            metadata();
            sectionTitle("Resumen de cumplimiento de requisitos");
            paragraph(summary.narrative(), 9, DARK);
            y -= 4;
            sectionTitle("Integrantes propuestos");
            for (int index = 0; index < trio.items().size(); index++) {
                member(index + 1, trio.items().get(index));
            }
            sectionTitle("Observaciones del comité");
            observations();
            if (hasText(trio.comments())) {
                sectionTitle("Comentario general");
                paragraph(trio.comments(), 10, DARK);
            }
        }

        private void newPage() throws IOException {
            closeContent();
            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);
            content = new PDPageContentStream(document, page);
            content.setNonStrokingColor(PURPLE);
            content.addRect(0, PDRectangle.A4.getHeight() - 72, PDRectangle.A4.getWidth(), 72);
            content.fill();
            drawText(content, BOLD, 12, WHITE, MARGIN, PDRectangle.A4.getHeight() - 34,
                    "UNIVERSIDAD CATÓLICA BOLIVIANA SAN PABLO");
            drawText(content, REGULAR, 8, WHITE, MARGIN, PDRectangle.A4.getHeight() - 50,
                    "Proceso de selección y reclutamiento");
            y = PDRectangle.A4.getHeight() - 98;
        }

        private void closeContent() throws IOException {
            if (content != null) {
                content.close();
                content = null;
            }
        }

        private void ensure(float required) throws IOException {
            if (y - required < PAGE_BOTTOM) newPage();
        }

        private void title(String value) throws IOException {
            ensure(40);
            drawText(content, BOLD, 23, DARK, MARGIN, y, value);
            y -= 31;
        }

        private void sectionTitle(String value) throws IOException {
            ensure(42);
            y -= 10;
            content.setNonStrokingColor(PURPLE);
            content.addRect(MARGIN, y - 4, 4, 18);
            content.fill();
            drawText(content, BOLD, 13, DARK, MARGIN + 12, y, value);
            y -= 25;
        }

        private void metadata() throws IOException {
            ensure(115);
            float top = y;
            content.setNonStrokingColor(LIGHT_PURPLE);
            content.addRect(MARGIN, top - 99, CONTENT_WIDTH, 99);
            content.fill();
            float left = MARGIN + 15;
            float right = MARGIN + CONTENT_WIDTH / 2 + 8;
            labelValue("Terna", trio.name(), left, top - 21);
            labelValue("Convocatoria", trio.callTitle(), left, top - 55);
            labelValue("Estado", statusLabel(trio.status()), right, top - 21);
            String generated = trio.generationDate() == null ? "Sin fecha"
                    : trio.generationDate().atZoneSameInstant(LA_PAZ).format(DATE_TIME);
            labelValue("Generada", generated, right, top - 55);
            labelValue("Responsable", defaultText(trio.createdBy(), "Sistema"), left, top - 86);
            labelValue("Versión de terna", "v" + trio.version(), right, top - 86);
            y = top - 109;
        }

        private void labelValue(String label, String value, float x, float baseline) throws IOException {
            drawText(content, BOLD, 7, PURPLE, x, baseline + 10, label.toUpperCase(Locale.ROOT));
            String fitted = truncate(value, 42);
            drawText(content, REGULAR, 9, DARK, x, baseline - 2, fitted);
        }

        private void member(int rank, TrioItemResponse item) throws IOException {
            List<String> justification = wrap(
                    defaultText(item.comment(), "Sin justificación registrada."), REGULAR, 9, CONTENT_WIDTH - 28
            );
            float required = 108 + justification.size() * 12;
            ensure(Math.min(required, 280));

            float top = y;
            content.setNonStrokingColor(LIGHT_PURPLE);
            content.addRect(MARGIN, top - 34, CONTENT_WIDTH, 34);
            content.fill();
            drawText(content, BOLD, 11, PURPLE, MARGIN + 12, top - 22,
                    rank + ". " + item.candidateName());
            String requirementScore = percent(item.requirementCompliancePercentage()) + " requisitos";
            drawText(content, BOLD, 10, PURPLE,
                    MARGIN + CONTENT_WIDTH - 12 - textWidth(BOLD, 10, requirementScore),
                    top - 22, requirementScore);
            y = top - 48;
            drawText(content, REGULAR, 8, MUTED, MARGIN + 12, y,
                    "Postulación " + item.postulationId() + " | Hoja de vida " + item.resumeId());
            y -= 20;
            drawText(content, REGULAR, 8, MUTED, MARGIN + 12, y,
                    "Perfil " + percent(item.profileCompletionPercentage())
                            + " | Indispensables " + (item.mandatoryRequirementsMet() ? "cumplidos" : "incompletos"));
            y -= 20;
            drawText(content, BOLD, 8, DARK, MARGIN + 12, y, "JUSTIFICACIÓN DE SELECCIÓN");
            y -= 14;
            for (String line : justification) {
                ensure(14);
                drawText(content, REGULAR, 9, DARK, MARGIN + 12, y, line);
                y -= 12;
            }
            y -= 5;
            content.setStrokingColor(BORDER);
            content.addRect(MARGIN, y - 5, CONTENT_WIDTH, top - y + 5);
            content.stroke();
            y -= 18;
        }

        private void observations() throws IOException {
            if (trio.observations().isEmpty()) {
                paragraph("Todavía no se registraron observaciones del comité.", 10, MUTED);
                return;
            }
            for (TrioObservationResponse observation : trio.observations()) {
                List<String> lines = wrap(observation.text(), REGULAR, 9, CONTENT_WIDTH - 24);
                ensure(38 + lines.size() * 12L);
                String date = observation.createdAt() == null ? ""
                        : observation.createdAt().atZoneSameInstant(LA_PAZ).format(DATE_TIME);
                drawText(content, BOLD, 9, PURPLE, MARGIN + 12, y,
                        defaultText(observation.author(), "Usuario") + (date.isBlank() ? "" : " | " + date));
                y -= 15;
                for (String line : lines) {
                    drawText(content, REGULAR, 9, DARK, MARGIN + 12, y, line);
                    y -= 12;
                }
                y -= 12;
            }
        }

        private void paragraph(String value, float size, Color color) throws IOException {
            List<String> lines = wrap(defaultText(value, "-"), REGULAR, size, CONTENT_WIDTH);
            ensure(lines.size() * (size + 4) + 6);
            for (String line : lines) {
                drawText(content, REGULAR, size, color, MARGIN, y, line);
                y -= size + 4;
            }
            y -= 4;
        }

        private void tableHeader(List<String> cells, List<Float> widths) throws IOException {
            content.setNonStrokingColor(PURPLE);
            content.addRect(MARGIN, y - 19, CONTENT_WIDTH, 23);
            content.fill();
            tableText(cells, widths, BOLD, 8, WHITE, y - 11);
            y -= 23;
        }

        private void tableRow(List<String> cells, List<Float> widths) throws IOException {
            content.setStrokingColor(BORDER);
            content.addRect(MARGIN, y - 18, CONTENT_WIDTH, 22);
            content.stroke();
            tableText(cells, widths, REGULAR, 8, DARK, y - 10);
            y -= 22;
        }

        private void tableText(
                List<String> cells,
                List<Float> widths,
                PDType1Font font,
                float size,
                Color color,
                float baseline
        ) throws IOException {
            float x = MARGIN + 8;
            for (int index = 0; index < cells.size(); index++) {
                drawText(content, font, size, color, x, baseline, cells.get(index));
                x += CONTENT_WIDTH * widths.get(index);
            }
        }
    }

    private static void drawText(
            PDPageContentStream content,
            PDType1Font font,
            float size,
            Color color,
            float x,
            float y,
            String value
    ) throws IOException {
        content.beginText();
        content.setFont(font, size);
        content.setNonStrokingColor(color);
        content.newLineAtOffset(x, y);
        content.showText(pdfSafe(value));
        content.endText();
    }

    private static List<String> wrap(String value, PDType1Font font, float size, float maxWidth) {
        String normalized = pdfSafe(defaultText(value, "-"));
        List<String> lines = new ArrayList<>();
        for (String paragraph : normalized.split("\\R", -1)) {
            if (paragraph.isBlank()) {
                lines.add("");
                continue;
            }
            StringBuilder current = new StringBuilder();
            for (String word : paragraph.trim().split("\\s+")) {
                String candidate = current.isEmpty() ? word : current + " " + word;
                if (!current.isEmpty() && textWidth(font, size, candidate) > maxWidth) {
                    lines.add(current.toString());
                    current = new StringBuilder(word);
                } else {
                    current = new StringBuilder(candidate);
                }
            }
            if (!current.isEmpty()) lines.add(current.toString());
        }
        return lines.isEmpty() ? List.of("-") : lines;
    }

    private static float textWidth(PDType1Font font, float size, String value) {
        try {
            return font.getStringWidth(pdfSafe(value)) / 1000f * size;
        } catch (IOException exception) {
            return value.length() * size * 0.52f;
        }
    }

    private static String truncate(String value, int maxLength) {
        String text = defaultText(value, "-");
        return text.length() <= maxLength ? text : text.substring(0, maxLength - 3) + "...";
    }

    private static String pdfSafe(String value) {
        String normalized = defaultText(value, "-")
                .replace('\u2013', '-')
                .replace('\u2014', '-')
                .replace('\u2018', '\'')
                .replace('\u2019', '\'')
                .replace('\u201c', '"')
                .replace('\u201d', '"')
                .replace('\u00a0', ' ');
        return new String(normalized.getBytes(StandardCharsets.ISO_8859_1), StandardCharsets.ISO_8859_1);
    }

    private static String percent(BigDecimal value) {
        return decimal(value) + "%";
    }

    private static String decimal(BigDecimal value) {
        return value == null ? "0.0" : String.format(Locale.US, "%.1f", value);
    }

    private static String defaultText(String value, String fallback) {
        return hasText(value) ? value.trim() : fallback;
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private static String statusLabel(TrioStatus status) {
        return switch (status) {
            case DRAFT -> "Borrador";
            case SUBMITTED -> "En revisión";
            case APPROVED -> "Aprobada";
            case OBSERVED -> "Observada";
        };
    }
}
