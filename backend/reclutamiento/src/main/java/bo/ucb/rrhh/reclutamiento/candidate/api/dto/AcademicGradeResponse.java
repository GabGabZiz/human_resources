package bo.ucb.rrhh.reclutamiento.candidate.api.dto;

import bo.ucb.rrhh.reclutamiento.candidate.domain.AcademicClassificationStatus;
import bo.ucb.rrhh.reclutamiento.candidate.domain.AcademicLevel;
import bo.ucb.rrhh.reclutamiento.candidate.domain.EducationType;

import java.math.BigDecimal;
import java.time.LocalDate;

public record AcademicGradeResponse(
        Long id,
        Long resumeId,
        String title,
        String institution,
        String grade,
        LocalDate graduationDate,
        AcademicLevel academicLevel,
        EducationType educationType,
        AcademicClassificationStatus classificationStatus,
        BigDecimal classificationConfidence
) {
}
