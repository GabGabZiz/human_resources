package bo.ucb.rrhh.reclutamiento.recruitment.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import jakarta.validation.Valid;

import java.time.LocalDate;
import java.util.List;

public record CallRequest(
        @NotBlank @Size(max = 200) String title,
        @NotBlank @Size(max = 10000) String description,
        @NotBlank @Size(max = 10000) String requirements,
        @NotBlank @Size(max = 150) String unit,
        @NotNull LocalDate publicationDate,
        @NotNull LocalDate deadline,
        @NotBlank String state,
        @Size(max = 50) String callCode,
        @Size(max = 50) String subjectCode,
        @Size(max = 200) String subjectName,
        @Min(0) Integer minimumProfessionalExperienceMonths,
        @Min(0) Integer minimumTeachingExperienceMonths,
        Boolean higherEducationDiplomaRequired,
        @Size(max = 30) String cvFormatVersion,
        @Size(max = 30) String subjectPlanFormatVersion,
        List<@Valid CallAcademicRequirementRequest> academicRequirements,
        List<@Valid CallDocumentRequirementRequest> documentRequirements,
        Long departmentId,
        Long subjectId
) {
}
