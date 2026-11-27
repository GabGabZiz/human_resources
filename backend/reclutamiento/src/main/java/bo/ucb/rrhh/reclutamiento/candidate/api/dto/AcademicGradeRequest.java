package bo.ucb.rrhh.reclutamiento.candidate.api.dto;

import bo.ucb.rrhh.reclutamiento.candidate.domain.AcademicLevel;
import bo.ucb.rrhh.reclutamiento.candidate.domain.EducationType;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record AcademicGradeRequest(
        @NotBlank @Size(max = 200) String title,
        @NotBlank @Size(max = 200) String institution,
        @NotBlank @Size(max = 100) String grade,
        @NotNull @PastOrPresent LocalDate graduationDate,
        AcademicLevel academicLevel,
        EducationType educationType
) {
}
