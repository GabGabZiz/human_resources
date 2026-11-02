package bo.ucb.rrhh.reclutamiento.recruitment.application;

import bo.ucb.rrhh.reclutamiento.candidate.application.ResumeNotFoundException;
import bo.ucb.rrhh.reclutamiento.candidate.domain.Candidate;
import bo.ucb.rrhh.reclutamiento.candidate.domain.Resume;
import bo.ucb.rrhh.reclutamiento.candidate.repository.ResumeRepository;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.CreatePostulationRequest;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.PostulationResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.StateTransitionRequest;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.StateTransitionResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.UpdatePostulationRequest;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.CallForApplication;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.CallState;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.Postulation;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.PostulationState;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.StateTransition;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.CallForApplicationRepository;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.PostulationRepository;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.StateTransitionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PostulationService {

    private static final Map<PostulationState, Set<PostulationState>> ALLOWED_TRANSITIONS = transitions();

    private final PostulationRepository postulationRepository;
    private final StateTransitionRepository transitionRepository;
    private final CallForApplicationRepository callRepository;
    private final ResumeRepository resumeRepository;

    @Transactional
    public PostulationResponse create(Long callId, CreatePostulationRequest request) {
        CallForApplication call = callRepository.findByIdForUpdate(callId)
                .orElseThrow(() -> callNotFound(callId));
        if (call.getState() != CallState.OPEN) {
            throw new RecruitmentConflictException(
                    "La convocatoria " + callId + " debe estar abierta para recibir postulaciones"
            );
        }

        Resume resume = resumeRepository.findDetailsById(request.resumeId())
                .orElseThrow(() -> new ResumeNotFoundException(request.resumeId()));
        if (postulationRepository.existsByResumeIdAndCallForApplicationId(request.resumeId(), callId)) {
            throw duplicate(request.resumeId(), callId);
        }

        Postulation postulation = new Postulation();
        postulation.setResume(resume);
        postulation.setCallForApplication(call);
        postulation.setReceptionDate(request.receptionDate());
        postulation.setState(PostulationState.RECEIVED);
        postulation.setSource(request.source().trim());
        postulation.setObservations(trimToNull(request.observations()));

        try {
            postulationRepository.saveAndFlush(postulation);
        } catch (DataIntegrityViolationException exception) {
            throw duplicate(request.resumeId(), callId);
        }

        StateTransition initialTransition = new StateTransition();
        initialTransition.setPostulation(postulation);
        initialTransition.setStateFrom(null);
        initialTransition.setStateTo(PostulationState.RECEIVED);
        initialTransition.setMotive("Registro de la postulación");
        transitionRepository.saveAndFlush(initialTransition);

        return toResponse(postulation);
    }

    public List<PostulationResponse> findAllByCall(Long callId) {
        if (!callRepository.existsById(callId)) {
            throw callNotFound(callId);
        }
        return postulationRepository.findByCallForApplicationIdOrderByRegisterDateDesc(callId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public PostulationResponse findById(Long id) {
        return toResponse(findPostulation(id));
    }

    public Page<PostulationResponse> search(
            Long callId,
            String state,
            String query,
            BigDecimal minimumScore,
            BigDecimal maximumScore,
            Pageable pageable
    ) {
        if (minimumScore != null && minimumScore.signum() < 0
                || maximumScore != null && maximumScore.signum() < 0) {
            throw new InvalidRecruitmentRequestException("Los puntajes de búsqueda no pueden ser negativos");
        }
        if (minimumScore != null && maximumScore != null
                && maximumScore.compareTo(minimumScore) < 0) {
            throw new InvalidRecruitmentRequestException(
                    "El puntaje máximo no puede ser menor que el puntaje mínimo"
            );
        }
        PostulationState parsedState = state == null || state.isBlank() ? null : parseState(state);
        return postulationRepository.search(
                callId, parsedState, trimToNull(query), minimumScore, maximumScore, pageable
        ).map(this::toResponse);
    }

    @Transactional
    public PostulationResponse update(Long id, UpdatePostulationRequest request) {
        Postulation postulation = postulationRepository.findDetailedByIdForUpdate(id)
                .orElseThrow(() -> postulationNotFound(id));
        postulation.setSource(request.source().trim());
        postulation.setRulesScore(request.rulesScore());
        postulation.setObservations(trimToNull(request.observations()));
        return toResponse(postulationRepository.saveAndFlush(postulation));
    }

    @Transactional
    public void delete(Long id) {
        if (!postulationRepository.existsById(id)) {
            throw postulationNotFound(id);
        }
        if (postulationRepository.countTrioItemsByPostulationId(id) > 0) {
            throw new RecruitmentConflictException(
                    "La postulación " + id + " no puede eliminarse porque pertenece a una terna"
            );
        }
        postulationRepository.deleteDirectById(id);
    }

    @Transactional
    public StateTransitionResponse transition(Long postulationId, StateTransitionRequest request) {
        Postulation postulation = postulationRepository.findDetailedByIdForUpdate(postulationId)
                .orElseThrow(() -> postulationNotFound(postulationId));
        PostulationState target = parseState(request.state());
        PostulationState current = postulation.getState();

        if (!ALLOWED_TRANSITIONS.get(current).contains(target)) {
            throw new RecruitmentConflictException(
                    "No se puede cambiar la postulación de " + current.apiValue()
                            + " a " + target.apiValue()
            );
        }

        postulation.setState(target);
        postulationRepository.saveAndFlush(postulation);

        StateTransition transition = new StateTransition();
        transition.setPostulation(postulation);
        transition.setStateFrom(current);
        transition.setStateTo(target);
        transition.setMotive(trimToNull(request.motive()));
        return toTransitionResponse(transitionRepository.saveAndFlush(transition));
    }

    public List<StateTransitionResponse> findTransitions(Long postulationId) {
        if (!postulationRepository.existsById(postulationId)) {
            throw postulationNotFound(postulationId);
        }
        return transitionRepository.findByPostulationIdOrderByTransitionDateAscIdAsc(postulationId)
                .stream()
                .map(this::toTransitionResponse)
                .toList();
    }

    private Postulation findPostulation(Long id) {
        return postulationRepository.findDetailedById(id)
                .orElseThrow(() -> postulationNotFound(id));
    }

    private PostulationState parseState(String value) {
        try {
            return PostulationState.from(value);
        } catch (IllegalArgumentException exception) {
            throw new InvalidRecruitmentRequestException(
                    "Estado de postulación inválido. Valores permitidos: received, in_review, observed, "
                            + "preselected, in_trio, approved, rejected, closed"
            );
        }
    }

    private PostulationResponse toResponse(Postulation postulation) {
        Resume resume = postulation.getResume();
        Candidate candidate = resume.getCandidate();
        CallForApplication call = postulation.getCallForApplication();
        return new PostulationResponse(
                postulation.getId(),
                resume.getId(),
                resume.getVersion(),
                candidate.getId(),
                fullName(candidate),
                call.getId(),
                call.getTitle(),
                postulation.getReceptionDate(),
                postulation.getRegisterDate(),
                postulation.getState().apiValue(),
                postulation.getSource(),
                postulation.getRulesScore(),
                postulation.getObservations()
        );
    }

    private StateTransitionResponse toTransitionResponse(StateTransition transition) {
        return new StateTransitionResponse(
                transition.getId(),
                transition.getPostulation().getId(),
                transition.getStateFrom() == null ? null : transition.getStateFrom().apiValue(),
                transition.getStateTo().apiValue(),
                transition.getMotive(),
                transition.getTransitionDate()
        );
    }

    private String fullName(Candidate candidate) {
        return Stream.of(candidate.getNames(), candidate.getFirstLastName(), candidate.getSecondLastName())
                .filter(value -> value != null && !value.isBlank())
                .map(String::trim)
                .reduce((left, right) -> left + " " + right)
                .orElse("");
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private RecruitmentNotFoundException callNotFound(Long id) {
        return new RecruitmentNotFoundException("No existe la convocatoria con identificador " + id);
    }

    private RecruitmentNotFoundException postulationNotFound(Long id) {
        return new RecruitmentNotFoundException("No existe la postulación con identificador " + id);
    }

    private RecruitmentConflictException duplicate(Long resumeId, Long callId) {
        return new RecruitmentConflictException(
                "El currículum " + resumeId + " ya está postulado a la convocatoria " + callId
        );
    }

    private static Map<PostulationState, Set<PostulationState>> transitions() {
        Map<PostulationState, Set<PostulationState>> transitions = new EnumMap<>(PostulationState.class);
        transitions.put(PostulationState.RECEIVED,
                Set.of(PostulationState.IN_REVIEW, PostulationState.REJECTED, PostulationState.CLOSED));
        transitions.put(PostulationState.IN_REVIEW,
                Set.of(PostulationState.OBSERVED, PostulationState.PRESELECTED,
                        PostulationState.REJECTED, PostulationState.CLOSED));
        transitions.put(PostulationState.OBSERVED,
                Set.of(PostulationState.IN_REVIEW, PostulationState.REJECTED, PostulationState.CLOSED));
        transitions.put(PostulationState.PRESELECTED,
                Set.of(PostulationState.IN_TRIO, PostulationState.APPROVED,
                        PostulationState.REJECTED, PostulationState.CLOSED));
        transitions.put(PostulationState.IN_TRIO,
                Set.of(PostulationState.APPROVED, PostulationState.REJECTED, PostulationState.CLOSED));
        transitions.put(PostulationState.APPROVED, Set.of(PostulationState.CLOSED));
        transitions.put(PostulationState.REJECTED, Set.of(PostulationState.CLOSED));
        transitions.put(PostulationState.CLOSED, Set.of());
        return Map.copyOf(transitions);
    }
}
