package bo.ucb.rrhh.reclutamiento.recruitment.api.dto;

import java.time.LocalDate;
import java.util.List;

public record CallResponse(
        Long id,
        String title,
        String description,
        String requirements,
        String unit,
        LocalDate publicationDate,
        LocalDate deadline,
        String state,
        String callCode,
        String subjectCode,
        String subjectName,
        int minimumProfessionalExperienceMonths,
        int minimumTeachingExperienceMonths,
        boolean higherEducationDiplomaRequired,
        String cvFormatVersion,
        String subjectPlanFormatVersion,
        List<CallAcademicRequirementResponse> academicRequirements,
        List<CallDocumentRequirementResponse> documentRequirements,
        Long departmentId,
        Long subjectId
) {
}
