package bo.ucb.rrhh.reclutamiento.recruitment.application;

import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.*;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.*;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.CallForApplicationRepository;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.PostulationRepository;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.AcademicDepartmentRepository;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.AcademicSubjectRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.HashSet;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CallForApplicationService {

    private final CallForApplicationRepository callRepository;
    private final PostulationRepository postulationRepository;
    private final AcademicDepartmentRepository departmentRepository;
    private final AcademicSubjectRepository subjectRepository;
    private final CallDeadlineLifecycleService deadlineLifecycleService;

    @Transactional
    public CallResponse create(CallRequest request) {
        CallForApplication call = new CallForApplication();
        applyFields(call, request, true);
        try {
            return toResponse(callRepository.saveAndFlush(call));
        } catch (DataIntegrityViolationException exception) {
            throw duplicatedCallCode(call.getCallCode());
        }
    }

    public List<CallResponse> findAll() {
        return callRepository.findAllByOrderByPublicationDateDescIdDesc()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public CallResponse findById(Long id) {
        return toResponse(findCall(id));
    }

    public Page<CallResponse> search(
            String query,
            String state,
            LocalDate publicationFrom,
            LocalDate deadlineTo,
            Pageable pageable
    ) {
        if (publicationFrom != null && deadlineTo != null && deadlineTo.isBefore(publicationFrom)) {
            throw new InvalidRecruitmentRequestException(
                    "La fecha límite de búsqueda no puede ser anterior a la fecha inicial"
            );
        }
        CallState parsedState = state == null || state.isBlank() ? null : parseState(state);
        return callRepository.search(
                trimToNull(query), parsedState, publicationFrom, deadlineTo, pageable
        ).map(this::toResponse);
    }

    @Transactional
    public CallResponse update(Long id, CallRequest request) {
        CallForApplication call = callRepository.findByIdForUpdate(id)
                .orElseThrow(() -> notFound(id));
        try {
            applyFields(call, request, false);
            return toResponse(callRepository.saveAndFlush(call));
        } catch (DataIntegrityViolationException exception) {
            throw duplicatedCallCode(call.getCallCode());
        }
    }

    @Transactional
    public void delete(Long id) {
        CallForApplication call = callRepository.findByIdForUpdate(id)
                .orElseThrow(() -> notFound(id));
        if (postulationRepository.existsByCallForApplicationId(id)
                || callRepository.countTriosByCallId(id) > 0) {
            throw new RecruitmentConflictException(
                    "La convocatoria " + id + " no puede eliminarse porque tiene información de reclutamiento asociada"
            );
        }
        try {
            callRepository.delete(call);
            callRepository.flush();
        } catch (DataIntegrityViolationException exception) {
            throw new RecruitmentConflictException(
                    "La convocatoria " + id + " no puede eliminarse porque tiene información de reclutamiento asociada"
            );
        }
    }

    private void applyFields(CallForApplication call, CallRequest request, boolean creating) {
        if (request.deadline().isBefore(request.publicationDate())) {
            throw new InvalidRecruitmentRequestException(
                    "La fecha límite no puede ser anterior a la fecha de publicación"
            );
        }

        CallState requestedState = parseState(request.state());
        CallState effectiveState = requestedState;
        boolean reopenedByDeadlineExtension = false;
        if (!creating) {
            effectiveState = deadlineLifecycleService.resolveStateAfterDeadlineEdit(
                    call.getState(),
                    call.getDeadline(),
                    request.deadline(),
                    requestedState
            );
            reopenedByDeadlineExtension = call.getState() == CallState.CLOSED
                    && effectiveState == CallState.OPEN
                    && !request.deadline().equals(call.getDeadline());
        }
        if (!creating && call.getState() != effectiveState && !reopenedByDeadlineExtension) {
            validateStateTransition(call.getState(), effectiveState);
        }

        call.setTitle(request.title().trim());
        if (request.callCode() != null || creating) {
            call.setCallCode(defaultIfBlank(
                    request.callCode(),
                    "CONV-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT)
            ));
        }
        if (request.subjectCode() != null || creating) {
            call.setSubjectCode(trimToNull(request.subjectCode()));
        }
        if (request.subjectName() != null || creating) {
            call.setSubjectName(defaultIfBlank(request.subjectName(), request.title().trim()));
        }
        call.setDescription(request.description().trim());
        call.setRequirements(request.requirements().trim());
        call.setUnit(request.unit().trim());
        applyCatalogSelection(call, request);
        call.setPublicationDate(request.publicationDate());
        call.setDeadline(request.deadline());
        if (request.minimumProfessionalExperienceMonths() != null || creating) {
            call.setMinimumProfessionalExperienceMonths(
                    request.minimumProfessionalExperienceMonths() == null
                            ? 0 : request.minimumProfessionalExperienceMonths()
            );
        }
        if (request.minimumTeachingExperienceMonths() != null || creating) {
            call.setMinimumTeachingExperienceMonths(
                    request.minimumTeachingExperienceMonths() == null
                            ? 0 : request.minimumTeachingExperienceMonths()
            );
        }
        if (request.higherEducationDiplomaRequired() != null || creating) {
            call.setHigherEducationDiplomaRequired(Boolean.TRUE.equals(request.higherEducationDiplomaRequired()));
        }
        if (request.cvFormatVersion() != null || creating) {
            call.setCvFormatVersion(trimToNull(request.cvFormatVersion()));
        }
        if (request.subjectPlanFormatVersion() != null || creating) {
            call.setSubjectPlanFormatVersion(trimToNull(request.subjectPlanFormatVersion()));
        }
        if (request.academicRequirements() != null) {
            replaceAcademicRequirements(call, request.academicRequirements());
        }
        if (request.documentRequirements() != null) {
            replaceDocumentRequirements(call, request.documentRequirements());
        }
        call.setState(effectiveState);
    }

    private void applyCatalogSelection(CallForApplication call, CallRequest request) {
        if (request.departmentId() == null && request.subjectId() == null) return;
        if (request.departmentId() == null || request.subjectId() == null) {
            throw new InvalidRecruitmentRequestException(
                    "Debes seleccionar tanto el departamento o carrera como la asignatura"
            );
        }

        AcademicDepartment department = departmentRepository.findById(request.departmentId())
                .orElseThrow(() -> new RecruitmentNotFoundException(
                        "No existe el departamento o carrera seleccionado"
                ));
        AcademicSubject subject = subjectRepository.findById(request.subjectId())
                .orElseThrow(() -> new RecruitmentNotFoundException(
                        "No existe la asignatura seleccionada"
                ));
        if (!department.isActive() || !subject.isActive()) {
            throw new InvalidRecruitmentRequestException(
                    "El departamento o la asignatura seleccionada no está disponible"
            );
        }
        if (!subject.getDepartment().getId().equals(department.getId())) {
            throw new InvalidRecruitmentRequestException(
                    "La asignatura seleccionada no pertenece al departamento o carrera indicado"
            );
        }

        call.setAcademicDepartment(department);
        call.setAcademicSubject(subject);
        call.setUnit(department.getName());
        call.setSubjectCode(subject.getCode());
        call.setSubjectName(subject.getName());
    }

    private void replaceAcademicRequirements(
            CallForApplication call,
            List<CallAcademicRequirementRequest> requests
    ) {
        Set<String> uniqueRequirements = new HashSet<>();
        List<CallAcademicRequirement> replacements = requests.stream().map(request -> {
            AcademicRequirementType type = parseAcademicType(request.type());
            String description = request.description().trim();
            String key = type.name() + "|" + description.toLowerCase(Locale.ROOT);
            if (!uniqueRequirements.add(key)) {
                throw new InvalidRecruitmentRequestException(
                        "No se puede repetir el mismo requisito académico en una convocatoria"
                );
            }
            CallAcademicRequirement requirement = new CallAcademicRequirement();
            requirement.setCallForApplication(call);
            requirement.setType(type);
            requirement.setDescription(description);
            requirement.setRequired(request.required() == null || request.required());
            requirement.setSortOrder(request.sortOrder() == null ? 0 : request.sortOrder());
            return requirement;
        }).toList();
        call.getAcademicRequirements().clear();
        if (call.getId() != null) callRepository.flush();
        call.getAcademicRequirements().addAll(replacements);
    }

    private void replaceDocumentRequirements(
            CallForApplication call,
            List<CallDocumentRequirementRequest> requests
    ) {
        Set<CallDocumentCode> uniqueCodes = new HashSet<>();
        List<CallDocumentRequirement> replacements = requests.stream().map(request -> {
            CallDocumentCode code = parseDocumentCode(request.code());
            if (!uniqueCodes.add(code)) {
                throw new InvalidRecruitmentRequestException(
                        "No se puede repetir el documento " + code.name() + " en una convocatoria"
                );
            }
            CallDocumentRequirement requirement = new CallDocumentRequirement();
            requirement.setCallForApplication(call);
            requirement.setCode(code);
            requirement.setLabel(request.label().trim());
            requirement.setRequired(request.required() == null || request.required());
            requirement.setFormatVersion(trimToNull(request.formatVersion()));
            requirement.setSortOrder(request.sortOrder() == null ? 0 : request.sortOrder());
            return requirement;
        }).toList();
        call.getDocumentRequirements().clear();
        if (call.getId() != null) callRepository.flush();
        call.getDocumentRequirements().addAll(replacements);
    }

    private AcademicRequirementType parseAcademicType(String value) {
        try {
            return AcademicRequirementType.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (RuntimeException exception) {
            throw new InvalidRecruitmentRequestException(
                    "Tipo de requisito académico inválido. Valores permitidos: undergraduate, postgraduate"
            );
        }
    }

    private CallDocumentCode parseDocumentCode(String value) {
        try {
            return CallDocumentCode.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (RuntimeException exception) {
            throw new InvalidRecruitmentRequestException(
                    "Código de documento de convocatoria inválido"
            );
        }
    }

    private void validateStateTransition(CallState current, CallState target) {
        Set<CallState> allowed = switch (current) {
            case DRAFT -> Set.of(CallState.OPEN, CallState.CLOSED);
            case OPEN -> Set.of(CallState.CLOSED);
            case CLOSED -> Set.of();
        };
        if (!allowed.contains(target)) {
            throw new RecruitmentConflictException(
                    "No se puede cambiar la convocatoria de " + current.apiValue()
                            + " a " + target.apiValue()
            );
        }
    }

    private CallState parseState(String value) {
        try {
            return CallState.from(value);
        } catch (IllegalArgumentException exception) {
            throw new InvalidRecruitmentRequestException(
                    "Estado de convocatoria inválido. Valores permitidos: draft, open, closed"
            );
        }
    }

    private CallForApplication findCall(Long id) {
        return callRepository.findById(id).orElseThrow(() -> notFound(id));
    }

    private RecruitmentNotFoundException notFound(Long id) {
        return new RecruitmentNotFoundException("No existe la convocatoria con identificador " + id);
    }

    private RecruitmentConflictException duplicatedCallCode(String callCode) {
        return new RecruitmentConflictException(
                "Ya existe una convocatoria con el número o código " + callCode
        );
    }

    private CallResponse toResponse(CallForApplication call) {
        return new CallResponse(
                call.getId(),
                call.getTitle(),
                call.getDescription(),
                call.getRequirements(),
                call.getUnit(),
                call.getPublicationDate(),
                call.getDeadline(),
                call.getState().apiValue(),
                call.getCallCode(),
                call.getSubjectCode(),
                call.getSubjectName(),
                call.getMinimumProfessionalExperienceMonths(),
                call.getMinimumTeachingExperienceMonths(),
                call.isHigherEducationDiplomaRequired(),
                call.getCvFormatVersion(),
                call.getSubjectPlanFormatVersion(),
                call.getAcademicRequirements().stream().map(requirement ->
                        new CallAcademicRequirementResponse(
                                requirement.getId(),
                                requirement.getType().name().toLowerCase(Locale.ROOT),
                                requirement.getDescription(),
                                requirement.isRequired(),
                                requirement.getSortOrder()
                        )
                ).toList(),
                call.getDocumentRequirements().stream().map(requirement ->
                        new CallDocumentRequirementResponse(
                                requirement.getId(),
                                requirement.getCode().name().toLowerCase(Locale.ROOT),
                                requirement.getLabel(),
                                requirement.isRequired(),
                                requirement.getFormatVersion(),
                                requirement.getSortOrder()
                        )
                ).toList(),
                call.getAcademicDepartment() == null ? null : call.getAcademicDepartment().getId(),
                call.getAcademicSubject() == null ? null : call.getAcademicSubject().getId()
        );
    }

    private String defaultIfBlank(String value, String fallback) {
        String trimmed = trimToNull(value);
        return trimmed == null ? fallback : trimmed;
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
