package bo.ucb.rrhh.reclutamiento.recruitment.api.dto;

import bo.ucb.rrhh.reclutamiento.candidate.domain.AcademicLevel;
import bo.ucb.rrhh.reclutamiento.candidate.domain.CandidateAvailability;
import bo.ucb.rrhh.reclutamiento.candidate.domain.EducationType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record TrioCandidatePreviewResponse(
        Long postulationId,
        Long candidateId,
        String candidateName,
        Long resumeId,
        BigDecimal score,
        BigDecimal profileCompletionPercentage,
        BigDecimal requirementCompliancePercentage,
        boolean mandatoryRequirementsMet,
        List<CallRequirementResultResponse> requirementResults,
        List<TrioCriterionResultResponse> criterionResults,
        AcademicLevel highestAcademicLevel,
        List<EducationType> educationTypes,
        String educationSummary,
        BigDecimal experienceYears,
        CandidateAvailability availability,
        LocalDate availableFrom
) {
}
