package bo.ucb.rrhh.reclutamiento.recruitment.application;

import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.CallRequest;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.CallResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.CallForApplication;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.CallState;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.CallForApplicationRepository;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.PostulationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CallForApplicationService {

    private final CallForApplicationRepository callRepository;
    private final PostulationRepository postulationRepository;

    @Transactional
    public CallResponse create(CallRequest request) {
        CallForApplication call = new CallForApplication();
        applyFields(call, request, true);
        return toResponse(callRepository.saveAndFlush(call));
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
        applyFields(call, request, false);
        return toResponse(callRepository.saveAndFlush(call));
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
        if (!creating && call.getState() != requestedState) {
            validateStateTransition(call.getState(), requestedState);
        }

        call.setTitle(request.title().trim());
        call.setDescription(request.description().trim());
        call.setRequirements(request.requirements().trim());
        call.setUnit(request.unit().trim());
        call.setPublicationDate(request.publicationDate());
        call.setDeadline(request.deadline());
        call.setState(requestedState);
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

    private CallResponse toResponse(CallForApplication call) {
        return new CallResponse(
                call.getId(),
                call.getTitle(),
                call.getDescription(),
                call.getRequirements(),
                call.getUnit(),
                call.getPublicationDate(),
                call.getDeadline(),
                call.getState().apiValue()
        );
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
