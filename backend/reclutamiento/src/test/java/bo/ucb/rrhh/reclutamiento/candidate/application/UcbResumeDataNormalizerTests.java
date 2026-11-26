package bo.ucb.rrhh.reclutamiento.candidate.application;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class UcbResumeDataNormalizerTests {

    @Test
    void uppercasesExtractedDescriptionsWhilePreservingSpanishCharactersAndContactValues() {
        UcbResumeData source = new UcbResumeData(
                new UcbResumeData.Personal(
                        "Núñez",
                        "Gómez",
                        "José Ángel",
                        null,
                        "ci",
                        "5042308-1A",
                        "La Paz",
                        "masculino",
                        "casado",
                        LocalDate.of(1990, 5, 10),
                        "Coroico",
                        "boliviana",
                        "Av. Héroes del Pacífico",
                        "Sopocachi",
                        "Gestora Pública",
                        "2-2441122",
                        "70123456",
                        "jose.nunez@ucb.edu.bo"
                ),
                List.of(new UcbResumeData.AcademicGradeData(
                        "Maestría en Educación",
                        "Universidad Católica Boliviana «San Pablo»",
                        "Maestría",
                        LocalDate.of(2024, 8, 1)
                )),
                List.of(),
                null,
                List.of(new UcbResumeData.ProfessionalExperienceData(
                        null,
                        "Fundación Ñandutí",
                        "Gerente de personas y cultura organizacional",
                        LocalDate.of(2020, 1, 1),
                        null
                )),
                List.of(),
                List.of(new UcbResumeData.CourseData(
                        "Seminario de contratación internacional",
                        "Unidroit",
                        "Roma, Italia",
                        null
                )),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of(new UcbResumeData.WorkReferenceData(
                        "María José Quiñones",
                        "Directora académica",
                        "Universidad Católica Boliviana",
                        "supervisión directa",
                        "72000000",
                        "maria.quinones@ucb.edu.bo"
                )),
                List.of(),
                List.of("La fecha requiere revisión manual.")
        );

        UcbResumeData normalized = UcbResumeDataNormalizer.uppercaseExtractedText(source);

        assertThat(normalized.personal().names()).isEqualTo("JOSÉ ÁNGEL");
        assertThat(normalized.personal().firstLastName()).isEqualTo("NÚÑEZ");
        assertThat(normalized.personal().address()).isEqualTo("AV. HÉROES DEL PACÍFICO");
        assertThat(normalized.personal().documentNumber()).isEqualTo("5042308-1A");
        assertThat(normalized.personal().email()).isEqualTo("jose.nunez@ucb.edu.bo");
        assertThat(normalized.academicGrades().get(0).title()).isEqualTo("MAESTRÍA EN EDUCACIÓN");
        assertThat(normalized.professionalExperiences().get(0).workPlace()).isEqualTo("FUNDACIÓN ÑANDUTÍ");
        assertThat(normalized.courses().get(0).city()).isEqualTo("ROMA");
        assertThat(normalized.courses().get(0).country()).isEqualTo("ITALIA");
        assertThat(normalized.workReferences().get(0).fullName()).isEqualTo("MARÍA JOSÉ QUIÑONES");
        assertThat(normalized.workReferences().get(0).email()).isEqualTo("maria.quinones@ucb.edu.bo");
        assertThat(normalized.warnings()).containsExactly("La fecha requiere revisión manual.");
    }
}
