package bo.ucb.rrhh.reclutamiento.shared.web;

import bo.ucb.rrhh.reclutamiento.candidate.application.AcademicGradeNotFoundException;
import bo.ucb.rrhh.reclutamiento.candidate.application.AffiliationNotFoundException;
import bo.ucb.rrhh.reclutamiento.candidate.application.AuditActivityNotFoundException;
import bo.ucb.rrhh.reclutamiento.candidate.application.CatalogEntryInUseException;
import bo.ucb.rrhh.reclutamiento.candidate.application.CatalogNotFoundException;
import bo.ucb.rrhh.reclutamiento.candidate.application.CandidateDeletionConflictException;
import bo.ucb.rrhh.reclutamiento.candidate.application.CandidateNotFoundException;
import bo.ucb.rrhh.reclutamiento.candidate.application.DuplicateCandidateException;
import bo.ucb.rrhh.reclutamiento.candidate.application.DuplicateCatalogEntryException;
import bo.ucb.rrhh.reclutamiento.candidate.application.DistinctionNotFoundException;
import bo.ucb.rrhh.reclutamiento.candidate.application.CurrentJobAlreadyExistsException;
import bo.ucb.rrhh.reclutamiento.candidate.application.CurrentJobNotFoundException;
import bo.ucb.rrhh.reclutamiento.candidate.application.CourseTaughtNotFoundException;
import bo.ucb.rrhh.reclutamiento.candidate.application.LanguageSkillNotFoundException;
import bo.ucb.rrhh.reclutamiento.candidate.application.InvalidExperienceDateRangeException;
import bo.ucb.rrhh.reclutamiento.candidate.application.ProfessionalExperienceNotFoundException;
import bo.ucb.rrhh.reclutamiento.candidate.application.PublicationNotFoundException;
import bo.ucb.rrhh.reclutamiento.candidate.application.ResumeDeletionConflictException;
import bo.ucb.rrhh.reclutamiento.candidate.application.ResumeNotFoundException;
import bo.ucb.rrhh.reclutamiento.candidate.application.RelativeDeclarationNotFoundException;
import bo.ucb.rrhh.reclutamiento.candidate.application.TeachingExperienceNotFoundException;
import bo.ucb.rrhh.reclutamiento.candidate.application.UnknownCatalogException;
import bo.ucb.rrhh.reclutamiento.candidate.application.WorkReferenceNotFoundException;
import bo.ucb.rrhh.reclutamiento.recruitment.application.InvalidRecruitmentRequestException;
import bo.ucb.rrhh.reclutamiento.recruitment.application.RecruitmentConflictException;
import bo.ucb.rrhh.reclutamiento.recruitment.application.RecruitmentNotFoundException;
import bo.ucb.rrhh.reclutamiento.security.application.NotAuthenticatedException;
import bo.ucb.rrhh.reclutamiento.security.application.SecurityConflictException;
import bo.ucb.rrhh.reclutamiento.security.application.SecurityResourceNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(SecurityResourceNotFoundException.class)
    public ResponseEntity<ProblemDetail> handleSecurityNotFound(
            SecurityResourceNotFoundException exception
    ) {
        return problem(HttpStatus.NOT_FOUND, "Recurso de seguridad no encontrado", exception.getMessage());
    }

    @ExceptionHandler(SecurityConflictException.class)
    public ResponseEntity<ProblemDetail> handleSecurityConflict(SecurityConflictException exception) {
        return problem(HttpStatus.CONFLICT, "Conflicto de seguridad", exception.getMessage());
    }

    @ExceptionHandler(NotAuthenticatedException.class)
    public ResponseEntity<ProblemDetail> handleNotAuthenticated(NotAuthenticatedException exception) {
        return problem(HttpStatus.UNAUTHORIZED, "Autenticación requerida", exception.getMessage());
    }

    @ExceptionHandler(RecruitmentNotFoundException.class)
    public ResponseEntity<ProblemDetail> handleRecruitmentNotFound(
            RecruitmentNotFoundException exception
    ) {
        return problem(HttpStatus.NOT_FOUND, "Recurso de reclutamiento no encontrado", exception.getMessage());
    }

    @ExceptionHandler(RecruitmentConflictException.class)
    public ResponseEntity<ProblemDetail> handleRecruitmentConflict(
            RecruitmentConflictException exception
    ) {
        return problem(HttpStatus.CONFLICT, "Conflicto en el proceso de reclutamiento", exception.getMessage());
    }

    @ExceptionHandler(InvalidRecruitmentRequestException.class)
    public ResponseEntity<ProblemDetail> handleInvalidRecruitmentRequest(
            InvalidRecruitmentRequestException exception
    ) {
        return problem(HttpStatus.BAD_REQUEST, "Solicitud de reclutamiento inválida", exception.getMessage());
    }

    @ExceptionHandler(CandidateNotFoundException.class)
    public ResponseEntity<ProblemDetail> handleNotFound(CandidateNotFoundException exception) {
        return problem(HttpStatus.NOT_FOUND, "Recurso no encontrado", exception.getMessage());
    }

    @ExceptionHandler(DuplicateCandidateException.class)
    public ResponseEntity<ProblemDetail> handleDuplicate(DuplicateCandidateException exception) {
        return problem(HttpStatus.CONFLICT, "Candidato duplicado", exception.getMessage());
    }

    @ExceptionHandler(CandidateDeletionConflictException.class)
    public ResponseEntity<ProblemDetail> handleDeletionConflict(
            CandidateDeletionConflictException exception
    ) {
        return problem(HttpStatus.CONFLICT, "No se puede eliminar el candidato", exception.getMessage());
    }

    @ExceptionHandler(ResumeNotFoundException.class)
    public ResponseEntity<ProblemDetail> handleResumeNotFound(ResumeNotFoundException exception) {
        return problem(HttpStatus.NOT_FOUND, "Currículum no encontrado", exception.getMessage());
    }

    @ExceptionHandler(ResumeDeletionConflictException.class)
    public ResponseEntity<ProblemDetail> handleResumeDeletionConflict(
            ResumeDeletionConflictException exception
    ) {
        return problem(HttpStatus.CONFLICT, "No se puede eliminar el currículum", exception.getMessage());
    }

    @ExceptionHandler(AcademicGradeNotFoundException.class)
    public ResponseEntity<ProblemDetail> handleAcademicGradeNotFound(
            AcademicGradeNotFoundException exception
    ) {
        return problem(HttpStatus.NOT_FOUND, "Grado académico no encontrado", exception.getMessage());
    }

    @ExceptionHandler(LanguageSkillNotFoundException.class)
    public ResponseEntity<ProblemDetail> handleLanguageSkillNotFound(
            LanguageSkillNotFoundException exception
    ) {
        return problem(HttpStatus.NOT_FOUND, "Idioma no encontrado", exception.getMessage());
    }

    @ExceptionHandler(CurrentJobNotFoundException.class)
    public ResponseEntity<ProblemDetail> handleCurrentJobNotFound(
            CurrentJobNotFoundException exception
    ) {
        return problem(HttpStatus.NOT_FOUND, "Empleo actual no encontrado", exception.getMessage());
    }

    @ExceptionHandler(CurrentJobAlreadyExistsException.class)
    public ResponseEntity<ProblemDetail> handleCurrentJobAlreadyExists(
            CurrentJobAlreadyExistsException exception
    ) {
        return problem(HttpStatus.CONFLICT, "El empleo actual ya existe", exception.getMessage());
    }

    @ExceptionHandler(ProfessionalExperienceNotFoundException.class)
    public ResponseEntity<ProblemDetail> handleProfessionalExperienceNotFound(
            ProfessionalExperienceNotFoundException exception
    ) {
        return problem(HttpStatus.NOT_FOUND, "Experiencia profesional no encontrada", exception.getMessage());
    }

    @ExceptionHandler(TeachingExperienceNotFoundException.class)
    public ResponseEntity<ProblemDetail> handleTeachingExperienceNotFound(
            TeachingExperienceNotFoundException exception
    ) {
        return problem(HttpStatus.NOT_FOUND, "Experiencia docente no encontrada", exception.getMessage());
    }

    @ExceptionHandler(CourseTaughtNotFoundException.class)
    public ResponseEntity<ProblemDetail> handleCourseTaughtNotFound(
            CourseTaughtNotFoundException exception
    ) {
        return problem(HttpStatus.NOT_FOUND, "Curso impartido no encontrado", exception.getMessage());
    }

    @ExceptionHandler(InvalidExperienceDateRangeException.class)
    public ResponseEntity<ProblemDetail> handleInvalidExperienceDateRange(
            InvalidExperienceDateRangeException exception
    ) {
        return problem(HttpStatus.BAD_REQUEST, "Rango de fechas inválido", exception.getMessage());
    }

    @ExceptionHandler({CatalogNotFoundException.class, UnknownCatalogException.class})
    public ResponseEntity<ProblemDetail> handleCatalogNotFound(RuntimeException exception) {
        return problem(HttpStatus.NOT_FOUND, "Catálogo no encontrado", exception.getMessage());
    }

    @ExceptionHandler(DuplicateCatalogEntryException.class)
    public ResponseEntity<ProblemDetail> handleDuplicateCatalogEntry(
            DuplicateCatalogEntryException exception
    ) {
        return problem(HttpStatus.CONFLICT, "Entrada de catálogo duplicada", exception.getMessage());
    }

    @ExceptionHandler(CatalogEntryInUseException.class)
    public ResponseEntity<ProblemDetail> handleCatalogEntryInUse(
            CatalogEntryInUseException exception
    ) {
        return problem(HttpStatus.CONFLICT, "Entrada de catálogo en uso", exception.getMessage());
    }

    @ExceptionHandler(PublicationNotFoundException.class)
    public ResponseEntity<ProblemDetail> handlePublicationNotFound(
            PublicationNotFoundException exception
    ) {
        return problem(HttpStatus.NOT_FOUND, "Publicación no encontrada", exception.getMessage());
    }

    @ExceptionHandler(AuditActivityNotFoundException.class)
    public ResponseEntity<ProblemDetail> handleAuditActivityNotFound(
            AuditActivityNotFoundException exception
    ) {
        return problem(HttpStatus.NOT_FOUND, "Actividad no encontrada", exception.getMessage());
    }

    @ExceptionHandler(DistinctionNotFoundException.class)
    public ResponseEntity<ProblemDetail> handleDistinctionNotFound(
            DistinctionNotFoundException exception
    ) {
        return problem(HttpStatus.NOT_FOUND, "Distinción no encontrada", exception.getMessage());
    }

    @ExceptionHandler(AffiliationNotFoundException.class)
    public ResponseEntity<ProblemDetail> handleAffiliationNotFound(
            AffiliationNotFoundException exception
    ) {
        return problem(HttpStatus.NOT_FOUND, "Afiliación no encontrada", exception.getMessage());
    }

    @ExceptionHandler(WorkReferenceNotFoundException.class)
    public ResponseEntity<ProblemDetail> handleWorkReferenceNotFound(
            WorkReferenceNotFoundException exception
    ) {
        return problem(HttpStatus.NOT_FOUND, "Referencia laboral no encontrada", exception.getMessage());
    }

    @ExceptionHandler(RelativeDeclarationNotFoundException.class)
    public ResponseEntity<ProblemDetail> handleRelativeDeclarationNotFound(
            RelativeDeclarationNotFoundException exception
    ) {
        return problem(HttpStatus.NOT_FOUND, "Declaración de familiar no encontrada", exception.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> handleValidation(MethodArgumentNotValidException exception) {
        Map<String, String> errors = new LinkedHashMap<>();
        exception.getBindingResult().getFieldErrors().forEach(error ->
                errors.putIfAbsent(error.getField(), error.getDefaultMessage())
        );

        ProblemDetail detail = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                "La solicitud contiene datos inválidos"
        );
        detail.setTitle("Error de validación");
        detail.setProperty("errors", errors);
        return ResponseEntity.badRequest().body(detail);
    }

    private ResponseEntity<ProblemDetail> problem(HttpStatus status, String title, String message) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(status, message);
        detail.setTitle(title);
        return ResponseEntity.status(status).body(detail);
    }
}
