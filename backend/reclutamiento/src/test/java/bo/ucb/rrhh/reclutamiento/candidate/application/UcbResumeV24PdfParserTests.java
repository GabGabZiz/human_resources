package bo.ucb.rrhh.reclutamiento.candidate.application;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class UcbResumeV24PdfParserTests {

    private final UcbResumePdfParser parser = new UcbResumePdfParser();

    @Test
    void detectsV24AndParsesAFlowingFourPageResume() throws IOException {
        UcbResumeData data = parser.parse(createV24Resume());

        assertThat(data.personal())
                .extracting(
                        UcbResumeData.Personal::firstLastName,
                        UcbResumeData.Personal::names,
                        UcbResumeData.Personal::documentNumber,
                        UcbResumeData.Personal::email
                )
                .containsExactly("Perez", "Ana Maria", "7654321", "ana.perez@ucb.edu.bo");
        assertThat(data.academicGrades()).singleElement().satisfies(grade -> {
            assertThat(grade.title()).isEqualTo("Maestria en Educacion");
            assertThat(grade.institution()).isEqualTo("Universidad Catolica Boliviana");
            assertThat(grade.date()).isEqualTo(LocalDate.of(2024, 3, 1));
        });
        assertThat(data.currentJob()).isNotNull().satisfies(currentJob -> {
            assertThat(currentJob.employer()).isEqualTo("UCB");
            assertThat(currentJob.position()).isEqualTo("Consultora Independiente");
            assertThat(currentJob.phone()).isEqualTo("2277000");
            assertThat(currentJob.address()).isEqualTo("La Paz");
            assertThat(currentJob.incorporationDate()).isEqualTo(LocalDate.of(2024, 1, 1));
        });
        assertThat(data.professionalExperiences()).singleElement().satisfies(experience -> {
            assertThat(experience.workPlace()).isEqualTo("Universidad Catolica Boliviana");
            assertThat(experience.position()).isEqualTo("Analista");
            assertThat(experience.startDate()).isEqualTo(LocalDate.of(2024, 7, 1));
        });
        assertThat(data.courses()).hasSize(1);
        assertThat(data.publications()).hasSize(1);
        assertThat(data.auditActivities()).singleElement().satisfies(activity ->
                assertThat(activity.date()).isEqualTo(LocalDate.of(2015, 5, 1))
        );
        assertThat(data.distinctions()).hasSize(1);
        assertThat(data.workReferences()).hasSize(2);
        assertThat(data.workReferences().get(0)).satisfies(reference -> {
            assertThat(reference.fullName()).isEqualTo("Luis Rivera");
            assertThat(reference.phone()).isEqualTo("76543210");
            assertThat(reference.email()).isEqualTo("lrivera@ucb.edu.bo");
        });
        assertThat(data.workReferences().get(1)).satisfies(reference -> {
            assertThat(reference.fullName()).isEqualTo("Sergio Criales");
            assertThat(reference.position()).isEqualTo("Director Internacional");
            assertThat(reference.institution()).isEqualTo("Aldeas SOS");
        });
    }

    private byte[] createV24Resume() throws IOException {
        try (PDDocument document = new PDDocument(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            for (int index = 0; index < 4; index++) {
                document.addPage(new PDPage(PDRectangle.LETTER));
            }

            write(document, 0, 250, 50, "Departamento de Recursos Humanos (V.24)");
            write(document, 0, 60, 70, "1. DATOS PERSONALES");
            write(document, 0, 80, 190, "Perez");
            write(document, 0, 190, 190, "Lopez");
            write(document, 0, 300, 190, "Ana Maria");
            write(document, 0, 80, 235, "7654321");
            write(document, 0, 200, 235, "La Paz");
            write(document, 0, 338, 235, "X");
            write(document, 0, 140, 280, "X");
            write(document, 0, 250, 280, "X");
            write(document, 0, 80, 325, "010190");
            write(document, 0, 230, 325, "La Paz");
            write(document, 0, 390, 325, "Boliviana");
            write(document, 0, 80, 365, "Av. Principal 123");
            write(document, 0, 390, 365, "Gestora Publica");
            write(document, 0, 80, 384, "Direccion domicilio");
            write(document, 0, 390, 384, "Gestora - Codigo Unico del Asegurado");
            write(document, 0, 220, 405, "71234567");
            write(document, 0, 360, 405, "ana.perez@ucb.edu.bo");
            write(document, 0, 80, 425, "Telefono Domicilio");
            write(document, 0, 220, 425, "Telefono Movil");
            write(document, 0, 360, 425, "Correo Electronico");

            write(document, 0, 60, 455, "2. FORMACION ACADEMICA");
            write(document, 0, 60, 475, "Grado(s) Academico(s) obtenido(s)");
            write(document, 0, 235, 495, "Universidad/Centro/Instituto");
            drawGrid(document, 0, new float[]{80, 230, 395, 455, 550}, 505, 545);
            write(document, 0, 90, 518, "Maestria en");
            write(document, 0, 90, 532, "Educacion");
            write(document, 0, 235, 518, "Universidad Catolica");
            write(document, 0, 235, 532, "Boliviana");
            write(document, 0, 400, 525, "Maestria");
            write(document, 0, 465, 525, "Marzo / 2024");
            write(document, 0, 60, 570, "Conocimientos de otros idiomas");
            write(document, 0, 90, 590, "Idioma (Especificar)");
            write(document, 0, 90, 610, "Ingles");
            write(document, 0, 220, 610, "X");

            write(document, 1, 60, 50, "3. DATOS PROFESIONALES ACTUALES");
            write(document, 1, 60, 85, "UCB");
            write(document, 1, 270, 75, "Consultora");
            write(document, 1, 270, 90, "Independiente");
            write(document, 1, 420, 85, "2277000");
            write(document, 1, 60, 105, "Nombre de la entidad donde trabaja");
            write(document, 1, 60, 130, "La Paz");
            write(document, 1, 500, 130, "010124");
            write(document, 1, 60, 145, "Direccion del trabajo");
            write(document, 1, 60, 180, "4. EXPERIENCIA PROFESIONAL");
            write(document, 1, 60, 210, "2020");
            write(document, 1, 60, 230, "Lugar de Trabajo");
            write(document, 1, 60, 280, "Universidad Catolica Boliviana");
            write(document, 1, 250, 280, "Analista");
            write(document, 1, 440, 280, "Julio / 2024");
            write(document, 1, 500, 280, "Actualidad");
            write(document, 1, 60, 320, "5. EXPERIENCIA DOCENTE");
            write(document, 1, 60, 350, "Asignatura");
            write(document, 1, 60, 430, "6. CURSOS Y SEMINARIOS IMPARTIDOS");
            write(document, 1, 60, 450, "Titulo del curso/seminario");
            write(document, 1, 60, 470, "Seleccion por competencias");
            write(document, 1, 270, 470, "UCB");
            write(document, 1, 400, 470, "La Paz / Bolivia");
            write(document, 1, 490, 470, "Enero / 2025");

            write(document, 2, 60, 50, "7. PUBLICACIONES");
            write(document, 2, 60, 70, "Titulo del libro o publicacion");
            write(document, 2, 60, 90, "Gestion del talento");
            write(document, 2, 325, 90, "La Paz");
            write(document, 2, 450, 90, "2025");
            write(document, 2, 520, 90, "1");
            write(document, 2, 60, 150, "8. ACTIVIDADES DE CONSULTORIA Y/O INVESTIGACION");
            write(document, 2, 60, 170, "Titulo de la consultoria/investigacion");
            write(document, 2, 60, 190, "Diagnostico institucional");
            write(document, 2, 285, 190, "UCB");
            write(document, 2, 430, 190, "1");
            write(document, 2, 500, 190, "05/15");
            write(document, 2, 60, 250, "9. PREMIOS Y DISTINCIONES");
            write(document, 2, 60, 270, "Tipo de distincion");
            write(document, 2, 60, 290, "INSTITUCIONAL");
            write(document, 2, 155, 290, "DIPLOMA");
            write(document, 2, 255, 290, "UCB");
            write(document, 2, 405, 290, "La Paz");
            write(document, 2, 490, 290, "2025");

            write(document, 3, 60, 50, "10. AFILIACION EN INSTITUCIONES/ASOCIACIONES");
            write(document, 3, 60, 70, "Institucion");
            write(document, 3, 60, 150, "11. REFERENCIAS LABORALES");
            write(document, 3, 60, 170, "Nombre Completo");
            drawGrid(document, 3, new float[]{60, 120, 215, 300, 385, 455, 560}, 180, 210);
            write(document, 3, 65, 190, "Luis Rivera");
            write(document, 3, 125, 190, "Director");
            write(document, 3, 220, 190, "UCB");
            write(document, 3, 305, 190, "Superior");
            write(document, 3, 390, 190, "76543210");
            write(document, 3, 460, 190, "lrivera@ucb.edu.bo");
            drawHorizontalRow(document, 3, 60, 560, 250);
            write(document, 3, 65, 225, "Sergio Criales");
            write(document, 3, 125, 225, "Director Internacional");
            write(document, 3, 220, 225, "Aldeas SOS");
            write(document, 3, 305, 225, "Supervisor");
            write(document, 3, 390, 225, "71234567");
            write(document, 3, 60, 300, "12. DECLARACION JURADA DE INCOMPATIBILIDADES");

            document.save(output);
            return output.toByteArray();
        }
    }

    private void write(PDDocument document, int pageIndex, float x, float yFromTop, String text) throws IOException {
        PDPage page = document.getPage(pageIndex);
        try (PDPageContentStream stream = new PDPageContentStream(
                document,
                page,
                PDPageContentStream.AppendMode.APPEND,
                true
        )) {
            stream.beginText();
            stream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 8);
            stream.newLineAtOffset(x, page.getMediaBox().getHeight() - yFromTop);
            stream.showText(text);
            stream.endText();
        }
    }

    private void drawGrid(
            PDDocument document,
            int pageIndex,
            float[] columns,
            float top,
            float bottom
    ) throws IOException {
        PDPage page = document.getPage(pageIndex);
        float height = page.getMediaBox().getHeight();
        try (PDPageContentStream stream = new PDPageContentStream(
                document,
                page,
                PDPageContentStream.AppendMode.APPEND,
                true
        )) {
            stream.moveTo(columns[0], height - top);
            stream.lineTo(columns[columns.length - 1], height - top);
            stream.moveTo(columns[0], height - bottom);
            stream.lineTo(columns[columns.length - 1], height - bottom);
            for (float column : columns) {
                stream.moveTo(column, height - top);
                stream.lineTo(column, height - bottom);
            }
            stream.stroke();
        }
    }

    private void drawHorizontalRow(
            PDDocument document,
            int pageIndex,
            float fromX,
            float toX,
            float yFromTop
    ) throws IOException {
        PDPage page = document.getPage(pageIndex);
        try (PDPageContentStream stream = new PDPageContentStream(
                document,
                page,
                PDPageContentStream.AppendMode.APPEND,
                true
        )) {
            stream.moveTo(fromX, page.getMediaBox().getHeight() - yFromTop);
            stream.lineTo(toX, page.getMediaBox().getHeight() - yFromTop);
            stream.stroke();
        }
    }
}
