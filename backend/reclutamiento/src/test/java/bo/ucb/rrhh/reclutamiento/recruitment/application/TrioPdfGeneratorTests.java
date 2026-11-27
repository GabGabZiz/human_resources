package bo.ucb.rrhh.reclutamiento.recruitment.application;

import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.TrioCriterionResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.TrioCriterionResultResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.TrioItemResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.TrioObservationResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.TrioResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.ProfileArea;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.TrioStatus;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TrioPdfGeneratorTests {

    @Test
    void generatesReadableCommitteeDocument() throws Exception {
        TrioResponse trio = sampleTrio();
        byte[] pdf = new TrioPdfGenerator().generate(trio, new TrioSummaryService(null).summarize(trio));

        assertArrayEquals("%PDF".getBytes(), java.util.Arrays.copyOf(pdf, 4));
        try (PDDocument document = Loader.loadPDF(pdf)) {
            String text = new PDFTextStripper().getText(document);
            assertTrue(document.getNumberOfPages() >= 2);
            assertTrue(text.contains("Informe de terna"));
            assertTrue(text.contains("Convocatoria Docente 2026"));
            assertTrue(text.contains("Resumen de cumplimiento"));
            assertTrue(text.contains("cumplimiento promedio"));
            assertTrue(text.contains("requisitos"));
            assertTrue(text.contains("Perfil"));
            assertTrue(text.contains("Ana María Pérez"));
            assertTrue(text.contains("JUSTIFICACIÓN DE SELECCIÓN"));
            assertTrue(text.contains("Observaciones del comité"));
        }

        String previewPath = System.getProperty("trio.pdf.preview");
        if (previewPath != null && !previewPath.isBlank()) {
            Path preview = Path.of(previewPath);
            Files.createDirectories(preview.getParent());
            Files.write(preview, pdf);
        }
    }

    private TrioResponse sampleTrio() {
        List<TrioCriterionResponse> criteria = List.of(
                new TrioCriterionResponse(1L, ProfileArea.PERSONAL_DATA, "Datos personales", bd("10")),
                new TrioCriterionResponse(2L, ProfileArea.ACADEMIC_FORMATION, "Formación académica", bd("15")),
                new TrioCriterionResponse(3L, ProfileArea.LANGUAGES, "Idiomas", bd("10")),
                new TrioCriterionResponse(4L, ProfileArea.PROFESSIONAL_EXPERIENCE, "Experiencia profesional", bd("20")),
                new TrioCriterionResponse(5L, ProfileArea.COURSES_AND_DISTINCTIONS, "Cursos y distinciones", bd("10")),
                new TrioCriterionResponse(6L, ProfileArea.REFERENCES, "Referencias", bd("5")),
                new TrioCriterionResponse(7L, ProfileArea.DOCUMENTS, "Documentos", bd("10")),
                new TrioCriterionResponse(8L, ProfileArea.EVALUATION_SCORE, "Puntaje de evaluación", bd("20"))
        );
        List<TrioItemResponse> members = List.of(
                member(1L, 101L, "Ana María Pérez", bd("91.4"), "Cumple ampliamente el perfil académico y profesional requerido."),
                member(2L, 102L, "Carlos Núñez Rojas", bd("86.2"), "Presenta experiencia relevante, referencias verificadas y una evaluación técnica sobresaliente."),
                member(3L, 103L, "Lucía Fernández", bd("82.7"), "Su formación y experiencia se ajustan a las necesidades de la convocatoria.")
        );
        return new TrioResponse(
                12L, 5L, "Convocatoria Docente 2026", "Terna final - Ingeniería de Sistemas",
                TrioStatus.SUBMITTED, "Analista RR. HH.", 2,
                OffsetDateTime.parse("2026-11-09T10:30:00-04:00"),
                "Documento preparado para consideración del comité.",
                7L, "Ponderación estándar", 2,
                bd("80"), bd("60"), bd("70"),
                3, true,
                criteria, members,
                List.of(new TrioObservationResponse(
                        1L, "Comité de selección",
                        "Se verificaron los respaldos y los puntajes antes de remitir la terna.",
                        OffsetDateTime.parse("2026-11-09T11:15:00-04:00")
                ))
        );
    }

    private TrioItemResponse member(Long id, Long postulationId, String name, BigDecimal score, String comment) {
        List<TrioCriterionResultResponse> results = List.of(
                result(ProfileArea.PERSONAL_DATA, "Datos personales", "10", "100", "10"),
                result(ProfileArea.ACADEMIC_FORMATION, "Formación académica", "15", "90", "13.5"),
                result(ProfileArea.LANGUAGES, "Idiomas", "10", "80", "8"),
                result(ProfileArea.PROFESSIONAL_EXPERIENCE, "Experiencia profesional", "20", "90", "18"),
                result(ProfileArea.COURSES_AND_DISTINCTIONS, "Cursos y distinciones", "10", "80", "8"),
                result(ProfileArea.REFERENCES, "Referencias", "5", "100", "5"),
                result(ProfileArea.DOCUMENTS, "Documentos", "10", "90", "9"),
                result(ProfileArea.EVALUATION_SCORE, "Puntaje de evaluación", "20", "85", "17")
        );
        return new TrioItemResponse(id, 12L, postulationId, 200L + id, name, 300L + id,
                "in_trio", score, bd("85"), bd("90"), true, comment, results);
    }

    private TrioCriterionResultResponse result(
            ProfileArea area,
            String label,
            String weight,
            String completion,
            String contribution
    ) {
        return new TrioCriterionResultResponse(area, label, bd(weight), bd(completion), bd(contribution));
    }

    private BigDecimal bd(String value) {
        return new BigDecimal(value);
    }
}
