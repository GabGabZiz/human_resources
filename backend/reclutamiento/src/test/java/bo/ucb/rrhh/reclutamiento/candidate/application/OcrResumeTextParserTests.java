package bo.ucb.rrhh.reclutamiento.candidate.application;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class OcrResumeTextParserTests {

    @Test
    void preservesPartialCurrentJobSoTheUserCanCompleteMissingFields() {
        String ocrText = """
                UNIVERSIDAD CATÓLICA BOLIVIANA SAN PABLO
                HOJA DE VIDA
                N° Documento de identidad
                3. DATOS PROFESIONALES ACTUALES
                Universidad Católica Boliviana        Analista de selección        22782222
                Nombre de la entidad donde trabaja        Ocupación/cargo        Teléfono Oficina
                Calle 2 de Obrajes
                Dirección del trabajo
                Fecha de incorporación (dd/mm/aa)
                4. EXPERIENCIA PROFESIONAL
                """;

        OcrResumeTextParser.Parsed parsed = new OcrResumeTextParser().parse(
                ocrText,
                List.of("professional"),
                88
        );

        assertThat(parsed.data().currentJob()).isNotNull().satisfies(currentJob -> {
            assertThat(currentJob.employer()).isEqualTo("Universidad Católica Boliviana");
            assertThat(currentJob.position()).isEqualTo("Analista de selección");
            assertThat(currentJob.incorporationDate()).isNull();
        });
        assertThat(parsed.data().warnings())
                .anyMatch(warning -> warning.contains("fecha de incorporación"));
    }

    @Test
    void normalizesCommonInstitutionalOcrErrorsWithoutInventingUnknownText() {
        String ocrText = """
                UNIVERSIDAD CATÓLICA BOLIVIANA SAN PABLO
                HOJA DE VIDA
                N° Documento de identidad
                2.1. Grado(s) Académico(s) obtenido(s)
                Titulo          Universidad Centro/Instituto      Grado    Fecha de titulación
                Bachiler en Humanidades        Colegio la Salle de Tanja        Secundaño        11/2009
                Ingeniera de Sistemas        Universidad Católica Bolviana San Pablo        Licenciatura        02/2016
                Diplomado en Educacion Superior        Escuela Milítar de Ingeniería        Diplomado        09/2018
                2.2. Conocimientos de otros idiomas
                EXPERIENCIA PROFESIONAL
                """;

        OcrResumeTextParser.Parsed parsed = new OcrResumeTextParser().parse(
                ocrText,
                List.of("academic"),
                80
        );

        assertThat(parsed.data().academicGrades())
                .extracting(UcbResumeData.AcademicGradeData::title)
                .containsExactly(
                        "Bachiller en Humanidades",
                        "Ingeniera de Sistemas",
                        "Diplomado en Educación Superior"
                );
        assertThat(parsed.data().academicGrades())
                .extracting(UcbResumeData.AcademicGradeData::institution)
                .containsExactly(
                        "Colegio La Salle de Tarija",
                        "Universidad Católica Boliviana San Pablo",
                        "Escuela Militar de Ingeniería"
                );
        assertThat(parsed.data().academicGrades().get(0).grade()).isEqualTo("Secundario");
    }

    @Test
    void mapsInstitutionalUcbTableRowsToTheirCorrectFields() {
        String ocrText = """
                UNIVERSIDAD CATÓLICA BOLIVIANA SAN PABLO
                HOJA DE VIDA
                Yáñez        Guzmán       María Lucero
                Primer Apelido      Segundo Apelido       Nombres        Apelido de Casada
                5042308          TARIJA      [x]   []
                N° Documento de identidad       Expedido en       CI   CI Extranjero   RUN   Pasaporte
                17/10/1991        La Paz        Boliviana
                Fecha de Nacimiento (dd/mm/aa)       Lugar de Nacimiento       Nacionalidad
                Av. Victor Zapana N°232, Bajo Seguencoma        Futuro de Bolivia
                Dirección domicilio        Zona        AFP
                22780560        71234567        lvanezguz@gmail.com
                Teléfono Domicilio        Teléfono Móvil        Correo Electrónico
                OCR FECHA NACIMIENTO UCB: 17/10/1991
                OCR LUGAR NACIMIENTO UCB: La Paz
                OCR NACIONALIDAD UCB: Boliviana
                OCR GENERO UCB: F
                OCR ESTADO CIVIL UCB: DIVORCIADO
                OCR DOMICILIO UCB: Av. Victor Zapana N*232, Bajo Seguencoma
                OCR AFP UCB: Futuro de Bolivla
                OCR TELEFONO DOMICILIO UCB: 22780560
                OCR TELEFONO MOVIL UCB: 77727733
                OCR CORREO UCB: luanezauzhd@gmail.com
                2.1. Grado(s) Académico(s) obtenido(s)
                Titulo          Universidad Centro/Instituto      Grado    Fecha de titulación
                Ingeniera de Sistemas        Universidad Católica Boliviana        Licenciatura        12/2016
                Diplomado en Educación Superior        Escuela Militar de Ingeniería        Diplomado        08/2018
                2.2. Conocimientos de otros idiomas
                3. DATOS PROFESIONALES ACTUALES
                Universidad Católica Boliviana        Docente Tiempo        22782222
                Completo
                Nombre de la entidad donde trabaja        Ocupación/cargo        Teléfono Oficina
                Calle 2 de Obrajes
                Dirección del trabajo
                0 1 0 2 2 3
                Fecha de incorporación (dd/mm/aa)
                EXPERIENCIA PROFESIONAL
                Año en que comenzó a trabajar en su profesión 2014
                Lugar de Trabajo                Cargo           Desde   Hasta
                Universidad Católica Boliviana        Docente de Tiempo Completo        02/2023        Actualidad
                Tudela & TH Consulting Group SRL        Auditor Encargado de Sistemas        02/2019        Actualidad
                Ruizmer SRL (Actualmente KPMG Bolivia)        Staff IRM        06/2014        07/2015
                Año en que comenzó a dar clases (en general) 2018
                OCR INICIO DOCENCIA GENERAL UCB: 2016
                OCR INICIO DOCENCIA INSTITUCION UCB: 2019
                OCR MATERIAS DICTADAS UCB
                Auditoria de Sistemas | Universidad Catolica Boliviana San Pablo | 02/2023 | 12203
                Programacion II | Universidad Catolica Boliviana San Pablo | 08/2021 | 12/2023
                Base de Datos I | Universidad Salesiana de Bolivia | 82016 | 07/2022
                Introduccion a la Programacion | Universidad Catolica Boliviana San Pablo | 02/2019 | 22023
                FIN OCR MATERIAS DICTADAS UCB
                Título del curso/seminario        Institución        Ciudad/País        Fecha
                """;

        OcrResumeTextParser.Parsed parsed = new OcrResumeTextParser().parse(
                ocrText,
                List.of("personal", "academic", "professional", "teaching", "courses"),
                92
        );

        UcbResumeData data = parsed.data();
        assertThat(data.personal().firstLastName()).isEqualTo("Yáñez");
        assertThat(data.personal().secondLastName()).isEqualTo("Guzmán");
        assertThat(data.personal().names()).isEqualTo("María Lucero");
        assertThat(data.personal().documentNumber()).isEqualTo("5042308");
        assertThat(data.personal().documentIssuedIn()).isEqualTo("TARIJA");
        assertThat(data.personal().gender()).isEqualTo("F");
        assertThat(data.personal().maritalStatus()).isEqualTo("DIVORCIADO");
        assertThat(data.personal().birthdate()).isEqualTo(LocalDate.of(1991, 10, 17));
        assertThat(data.personal().birthPlace()).isEqualTo("La Paz");
        assertThat(data.personal().nationality()).isEqualTo("Boliviana");
        assertThat(data.personal().address()).isEqualTo("Av. Victor Zapana N°232");
        assertThat(data.personal().zone()).isEqualTo("Bajo Seguencoma");
        assertThat(data.personal().pensionFund()).isEqualTo("Futuro de Bolivia");
        assertThat(data.personal().homeTelephone()).isEqualTo("22780560");
        assertThat(data.personal().cellphone()).isEqualTo("77727733");
        assertThat(data.personal().email()).isEqualTo("lyanezguz@gmail.com");

        assertThat(data.academicGrades())
                .extracting(UcbResumeData.AcademicGradeData::title)
                .containsExactly("Ingeniera de Sistemas", "Diplomado en Educación Superior");
        assertThat(data.currentJob()).isNotNull().satisfies(currentJob -> {
            assertThat(currentJob.employer()).isEqualTo("Universidad Católica Boliviana");
            assertThat(currentJob.position()).isEqualTo("Docente Tiempo Completo");
            assertThat(currentJob.phone()).isEqualTo("22782222");
            assertThat(currentJob.address()).isEqualTo("Calle 2 de Obrajes");
            assertThat(currentJob.incorporationDate()).isEqualTo(LocalDate.of(2023, 2, 1));
        });
        assertThat(data.professionalExperiences())
                .extracting(UcbResumeData.ProfessionalExperienceData::workPlace)
                .containsExactly(
                        "Universidad Católica Boliviana",
                        "Tudela & TH Consulting Group SRL",
                        "Ruizmer SRL (Actualmente KPMG Bolivia)"
                );
        assertThat(data.professionalExperiences().get(0).position()).isEqualTo("Docente de Tiempo Completo");
        assertThat(data.professionalExperiences().get(0).startDate()).isEqualTo(LocalDate.of(2023, 2, 1));
        assertThat(data.professionalExperiences().get(2).endDate()).isEqualTo(LocalDate.of(2015, 7, 1));
        assertThat(data.teachingExperiences()).hasSize(4);
        assertThat(data.teachingExperiences().get(0).subject()).isEqualTo("Auditoría de Sistemas");
        assertThat(data.teachingExperiences().get(0).university()).isEqualTo("Universidad Católica Boliviana San Pablo");
        assertThat(data.teachingExperiences().get(0).teachingStartDate()).isEqualTo(LocalDate.of(2016, 1, 1));
        assertThat(data.teachingExperiences().get(0).ucbTeachingStartDate()).isEqualTo(LocalDate.of(2019, 1, 1));
        assertThat(data.teachingExperiences().get(0).endDate()).isEqualTo(LocalDate.of(2023, 12, 1));
        assertThat(data.teachingExperiences().get(1).subject()).isEqualTo("Programación II");
        assertThat(data.teachingExperiences().get(1).startDate()).isEqualTo(LocalDate.of(2021, 8, 1));
        assertThat(data.teachingExperiences().get(1).endDate()).isEqualTo(LocalDate.of(2023, 12, 1));
        assertThat(data.teachingExperiences().get(2).subject()).isEqualTo("Base de Datos I");
        assertThat(data.teachingExperiences().get(2).startDate()).isEqualTo(LocalDate.of(2016, 8, 1));
        assertThat(data.teachingExperiences().get(3).endDate()).isEqualTo(LocalDate.of(2023, 12, 1));
        assertThat(data.courses()).isEmpty();
    }
}
