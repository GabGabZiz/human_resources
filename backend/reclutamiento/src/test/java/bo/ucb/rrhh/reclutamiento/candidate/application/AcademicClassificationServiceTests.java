package bo.ucb.rrhh.reclutamiento.candidate.application;

import bo.ucb.rrhh.reclutamiento.candidate.domain.AcademicClassificationStatus;
import bo.ucb.rrhh.reclutamiento.candidate.domain.AcademicLevel;
import bo.ucb.rrhh.reclutamiento.candidate.domain.EducationType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AcademicClassificationServiceTests {

    private final AcademicClassificationService service = new AcademicClassificationService();

    @Test
    void classifiesMastersAsFormalAcademicLevel() {
        AcademicClassificationService.Classification result =
                service.classify("Maestría en Gestión de Recursos Humanos", "Magíster");

        assertThat(result.educationType()).isEqualTo(EducationType.FORMAL_DEGREE);
        assertThat(result.academicLevel()).isEqualTo(AcademicLevel.MASTER);
        assertThat(result.status()).isEqualTo(AcademicClassificationStatus.INFERRED);
    }

    @Test
    void keepsDiplomaSeparateEvenWhenTitleMentionsMasters() {
        AcademicClassificationService.Classification result =
                service.classify("Diplomado de preparación para maestría", "Diplomado");

        assertThat(result.educationType()).isEqualTo(EducationType.DIPLOMA);
        assertThat(result.academicLevel()).isNull();
    }

    @Test
    void sendsUnknownEducationToManualReview() {
        AcademicClassificationService.Classification result =
                service.classify("Programa avanzado de liderazgo", "Egresado");

        assertThat(result.educationType()).isEqualTo(EducationType.OTHER);
        assertThat(result.status()).isEqualTo(AcademicClassificationStatus.PENDING_REVIEW);
    }
}
