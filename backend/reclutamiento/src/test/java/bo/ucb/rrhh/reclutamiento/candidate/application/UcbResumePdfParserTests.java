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
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class UcbResumePdfParserTests {

    private final UcbResumePdfParser parser = new UcbResumePdfParser();

    @Test
    void separatesWorkPlacePositionAndDatesUsingTheUcbTableColumns() throws IOException {
        UcbResumeData data = parser.parse(createUcbResume());

        List<UcbResumeData.ProfessionalExperienceData> experiences = data.professionalExperiences();
        assertThat(data.currentJob()).isNotNull().satisfies(currentJob -> {
            assertThat(currentJob.employer()).isEqualTo("Universidad Catolica Boliviana");
            assertThat(currentJob.position()).isEqualTo("Docente Tiempo Completo");
            assertThat(currentJob.phone()).isEqualTo("22782222");
            assertThat(currentJob.address()).isEqualTo("Calle 2 de Obrajes");
            assertThat(currentJob.incorporationDate()).isEqualTo(LocalDate.of(2023, 2, 1));
        });
        assertThat(experiences).hasSize(4);
        assertThat(experiences.get(0))
                .extracting(
                        UcbResumeData.ProfessionalExperienceData::workPlace,
                        UcbResumeData.ProfessionalExperienceData::position,
                        UcbResumeData.ProfessionalExperienceData::startDate,
                        UcbResumeData.ProfessionalExperienceData::endDate
                )
                .containsExactly(
                        "Universidad Catolica Boliviana San Pablo La Paz",
                        "Docente de Tiempo Completo",
                        LocalDate.of(2023, 2, 1),
                        null
                );
        assertThat(experiences.get(1).position()).isEqualTo("Auditor Encargado de Sistemas");
        assertThat(experiences.get(2).position()).isEqualTo("Auditor de Sistemas Filiales");
        assertThat(experiences.get(3))
                .extracting(
                        UcbResumeData.ProfessionalExperienceData::workPlace,
                        UcbResumeData.ProfessionalExperienceData::position,
                        UcbResumeData.ProfessionalExperienceData::startDate,
                        UcbResumeData.ProfessionalExperienceData::endDate
                )
                .containsExactly(
                        "Ruizmier SRL (Actualmente KPMG Bolivia)",
                        "Staff IRM (Information Risk Managment)",
                        LocalDate.of(2014, 6, 1),
                        LocalDate.of(2015, 7, 1)
                );
    }

    @Test
    void separatesWorkReferenceColumnsAndPreservesWrappedValues() throws IOException {
        List<UcbResumeData.WorkReferenceData> references = parser.parse(createUcbResume()).workReferences();

        assertThat(references).hasSize(3);
        assertThat(references.get(0))
                .extracting(
                        UcbResumeData.WorkReferenceData::fullName,
                        UcbResumeData.WorkReferenceData::position,
                        UcbResumeData.WorkReferenceData::institution,
                        UcbResumeData.WorkReferenceData::relationship,
                        UcbResumeData.WorkReferenceData::phone,
                        UcbResumeData.WorkReferenceData::email
                )
                .containsExactly(
                        "Orlando Rivera",
                        "Director de Carrera",
                        "UCB La Paz",
                        "Inmediato Superior",
                        null,
                        "orivera@ucb.edu.bo"
                );
        assertThat(references.get(1))
                .extracting(
                        UcbResumeData.WorkReferenceData::fullName,
                        UcbResumeData.WorkReferenceData::position,
                        UcbResumeData.WorkReferenceData::institution,
                        UcbResumeData.WorkReferenceData::relationship,
                        UcbResumeData.WorkReferenceData::phone,
                        UcbResumeData.WorkReferenceData::email
                )
                .containsExactly(
                        "Willy Tudela Cornejo",
                        "Socio Senior",
                        "Tudela & TH Consulting Group SRL",
                        "Socio de la Empresa",
                        "22442188",
                        "willytudela@tniaudit.com"
                );
        assertThat(references.get(2))
                .extracting(
                        UcbResumeData.WorkReferenceData::fullName,
                        UcbResumeData.WorkReferenceData::position,
                        UcbResumeData.WorkReferenceData::institution,
                        UcbResumeData.WorkReferenceData::relationship,
                        UcbResumeData.WorkReferenceData::phone,
                        UcbResumeData.WorkReferenceData::email
                )
                .containsExactly(
                        "Luz Mila Guzman",
                        "Directora de Carrera",
                        "Universidad Salesiana de Bolivia",
                        "Inmediato Superior",
                        "73023035",
                        null
                );
    }

    @Test
    void separatesDistinctionOrganizationAndPlaceColumns() throws IOException {
        List<UcbResumeData.DistinctionData> distinctions = parser.parse(createUcbResume()).distinctions();

        assertThat(distinctions).hasSize(5);
        assertThat(distinctions.get(0))
                .extracting(
                        UcbResumeData.DistinctionData::type,
                        UcbResumeData.DistinctionData::distinctionClass,
                        UcbResumeData.DistinctionData::organization,
                        UcbResumeData.DistinctionData::place,
                        UcbResumeData.DistinctionData::date
                )
                .containsExactly(
                        "INSTITUCIONAL",
                        "DIPLOMA",
                        "Universidad Catolica Boliviana San Pablo",
                        "La Paz Bolivia Excelencia Docente",
                        LocalDate.of(2023, 10, 1)
                );
        assertThat(distinctions.get(1).date()).isEqualTo(LocalDate.of(2021, 9, 1));
        assertThat(distinctions.get(2).place()).isEqualTo("La Paz Bolivia Excelencia Academica");
        assertThat(distinctions.get(3).date()).isEqualTo(LocalDate.of(2013, 7, 1));
        assertThat(distinctions.get(4))
                .extracting(
                        UcbResumeData.DistinctionData::type,
                        UcbResumeData.DistinctionData::organization,
                        UcbResumeData.DistinctionData::place,
                        UcbResumeData.DistinctionData::date
                )
                .containsExactly(
                        "NACIONAL",
                        "ACM ICPC - South",
                        "Bolivia Honorable Mention",
                        LocalDate.of(2011, 11, 1)
                );
    }

    private byte[] createUcbResume() throws IOException {
        try (PDDocument document = new PDDocument(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            for (int index = 0; index < 5; index++) {
                document.addPage(new PDPage(PDRectangle.LETTER));
            }

            write(document, 0, 60, 50, "HOJA DE VIDA");
            write(document, 0, 60, 70, "DATOS PERSONALES");
            write(document, 0, 60, 90, "FORMACION ACADEMICA");
            write(document, 0, 80, 200, "Yanez");
            write(document, 0, 300, 200, "Maria");
            write(document, 0, 80, 245, "1234567");

            write(document, 1, 60, 50, "EXPERIENCIA PROFESIONAL");
            write(document, 1, 60, 70, "EXPERIENCIA DOCENTE");
            write(document, 1, 60, 120, "Universidad Catolica Boliviana");
            write(document, 1, 270, 110, "Docente Tiempo");
            write(document, 1, 270, 130, "Completo");
            write(document, 1, 420, 120, "22782222");
            write(document, 1, 60, 170, "Calle 2 de Obrajes");
            write(document, 1, 450, 170, "010223");
            write(document, 1, 60, 250, "2014");
            writeExperience(document, 300,
                    "Universidad Catolica Boliviana San Pablo La Paz",
                    "Docente de Tiempo Completo", "02/2023", "Actualidad");
            writeExperience(document, 310,
                    "Tudela & TH Consulting Group SRL",
                    "Auditor Encargado de Sistemas", "02/2019", "Actualidad");
            writeExperience(document, 320,
                    "Grupo Mercantil Santa Cruz",
                    "Auditor de Sistemas Filiales", "04/2016", "08/2016");
            writeExperience(document, 330,
                    "Ruizmier SRL (Actualmente KPMG Bolivia)",
                    "Staff IRM (Information Risk Managment)", "06/2014", "07/2015");

            writeDistinction(document, 650, "INSTITUCIONAL", "DIPLOMA",
                    "Universidad Catolica Boliviana San", "La Paz Bolivia", "10/2023");
            write(document, 3, 262, 659, "Pablo");
            write(document, 3, 403, 659, "Excelencia Docente");
            writeDistinction(document, 670, "INSTITUCIONAL", "DIPLOMA",
                    "Universidad Catolica Boliviana San", "La Paz Bolivia", "09/2021");
            write(document, 3, 262, 679, "Pablo");
            write(document, 3, 403, 679, "Excelencia Docente");
            writeDistinction(document, 690, "INSTITUCIONAL", "DIPLOMA",
                    "Universidad Catolica Boliviana San", "La Paz Bolivia", "12/2012");
            write(document, 3, 262, 699, "Pablo");
            write(document, 3, 403, 699, "Excelencia Academica");
            writeDistinction(document, 710, "INSTITUCIONAL", "DIPLOMA",
                    "Universidad Catolica Boliviana San", "La Paz Bolivia", "07/2013");
            write(document, 3, 262, 719, "Pablo");
            write(document, 3, 403, 719, "Excelencia Academica");
            writeDistinction(document, 730, "NACIONAL", "DIPLOMA",
                    "ACM ICPC - South", "Bolivia", "11/2011");
            write(document, 3, 403, 739, "Honorable Mention");

            write(document, 4, 60, 50, "REFERENCIAS LABORALES");
            writeWorkReference(document, 215,
                    "Orlando Rivera", "Director de", "UCB La Paz", "Inmediato Superior",
                    null, "orivera@ucb.edu.bo");
            write(document, 4, 155, 224, "Carrera");
            writeWorkReference(document, 235,
                    "Willy Tudela Cornejo", "Socio Senior", "Tudela & TH", "Socio de la Empresa",
                    "2 2442188", "willytudela@tniaudit.co");
            write(document, 4, 219, 244, "Consulting Group SRL");
            write(document, 4, 458, 244, "m");
            writeWorkReference(document, 260,
                    "Luz Mila Guzman", "Directora de", "Universidad", "Inmediato Superior",
                    "73023035", null);
            write(document, 4, 155, 269, "Carrera");
            write(document, 4, 219, 269, "Salesiana de Bolivia");

            document.save(output);
            return output.toByteArray();
        }
    }

    private void writeExperience(
            PDDocument document,
            float y,
            String workPlace,
            String position,
            String start,
            String end
    ) throws IOException {
        write(document, 1, 68, y, workPlace);
        write(document, 1, 254, y, position);
        write(document, 1, 445, y, start);
        write(document, 1, 502, y, end);
    }

    private void writeWorkReference(
            PDDocument document,
            float y,
            String name,
            String position,
            String institution,
            String relationship,
            String phone,
            String email
    ) throws IOException {
        write(document, 4, 68, y, name);
        write(document, 4, 155, y, position);
        write(document, 4, 219, y, institution);
        write(document, 4, 304, y, relationship);
        if (phone != null) write(document, 4, 389, y, phone);
        if (email != null) write(document, 4, 458, y, email);
    }

    private void writeDistinction(
            PDDocument document,
            float y,
            String type,
            String distinctionClass,
            String organization,
            String place,
            String date
    ) throws IOException {
        write(document, 3, 68, y, type);
        write(document, 3, 162, y, distinctionClass);
        write(document, 3, 262, y, organization);
        write(document, 3, 403, y, place);
        write(document, 3, 495, y, date);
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
}
