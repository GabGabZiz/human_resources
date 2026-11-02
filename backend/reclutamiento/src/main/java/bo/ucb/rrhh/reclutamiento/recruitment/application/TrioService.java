package bo.ucb.rrhh.reclutamiento.recruitment.application;

import bo.ucb.rrhh.reclutamiento.candidate.domain.Candidate;
import bo.ucb.rrhh.reclutamiento.candidate.domain.Resume;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.TrioItemRequest;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.TrioItemResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.TrioRequest;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.TrioResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.UpdateTrioItemRequest;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.CallForApplication;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.CallState;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.Postulation;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.PostulationState;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.StateTransition;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.Trio;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.TrioItem;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.CallForApplicationRepository;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.PostulationRepository;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.StateTransitionRepository;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.TrioItemRepository;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.TrioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TrioService {

    private static final int MAX_MEMBERS = 3;

    private final TrioRepository trioRepository;
    private final TrioItemRepository itemRepository;
    private final CallForApplicationRepository callRepository;
    private final PostulationRepository postulationRepository;
    private final StateTransitionRepository transitionRepository;

    @Transactional
    public TrioResponse create(Long callId, TrioRequest request) {
        CallForApplication call = callRepository.findByIdForUpdate(callId)
                .orElseThrow(() -> callNotFound(callId));
        if (call.getState() == CallState.DRAFT) {
            throw new RecruitmentConflictException(
                    "No se puede crear una terna para una convocatoria en borrador"
            );
        }

        Trio trio = new Trio();
        trio.setCallForApplication(call);
        trio.setComments(trimToNull(request.comments()));
        return toResponse(trioRepository.saveAndFlush(trio));
    }

    public List<TrioResponse> findAllByCall(Long callId) {
        if (!callRepository.existsById(callId)) {
            throw callNotFound(callId);
        }
        return trioRepository.findByCallForApplicationIdOrderByGenerationDateDescIdDesc(callId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public TrioResponse findById(Long id) {
        return toResponse(findTrio(id));
    }

    @Transactional
    public TrioResponse update(Long id, TrioRequest request) {
        Trio trio = trioRepository.findDetailedByIdForUpdate(id)
                .orElseThrow(() -> trioNotFound(id));
        trio.setComments(trimToNull(request.comments()));
        return toResponse(trioRepository.saveAndFlush(trio));
    }

    @Transactional
    public void delete(Long id) {
        trioRepository.findDetailedByIdForUpdate(id).orElseThrow(() -> trioNotFound(id));
        List<Long> postulationIds = itemRepository.findPostulationIdsByTrioId(id);
        itemRepository.deleteAllDirectByTrioId(id);

        postulationIds.forEach(postulationId -> resetStateIfNoLongerInTrio(postulationId, id));
        trioRepository.deleteById(id);
        trioRepository.flush();
    }

    @Transactional
    public TrioItemResponse addItem(Long trioId, TrioItemRequest request) {
        Trio trio = trioRepository.findDetailedByIdForUpdate(trioId)
                .orElseThrow(() -> trioNotFound(trioId));
        if (itemRepository.countByTrioId(trioId) >= MAX_MEMBERS) {
            throw new RecruitmentConflictException("La terna " + trioId + " ya tiene tres integrantes");
        }

        Postulation postulation = postulationRepository.findDetailedByIdForUpdate(request.postulationId())
                .orElseThrow(() -> postulationNotFound(request.postulationId()));
        if (!postulation.getCallForApplication().getId().equals(trio.getCallForApplication().getId())) {
            throw new RecruitmentConflictException(
                    "La postulación " + request.postulationId()
                            + " no pertenece a la convocatoria de la terna " + trioId
            );
        }
        if (postulation.getState() != PostulationState.PRESELECTED
                && postulation.getState() != PostulationState.IN_TRIO) {
            throw new RecruitmentConflictException(
                    "La postulación " + request.postulationId()
                            + " debe estar preselected o in_trio para incorporarse a una terna"
            );
        }
        if (itemRepository.existsByTrioIdAndPostulationId(trioId, request.postulationId())) {
            throw duplicateItem(trioId, request.postulationId());
        }

        TrioItem item = new TrioItem();
        item.setTrio(trio);
        item.setPostulation(postulation);
        item.setScore(request.score());
        item.setComment(trimToNull(request.comment()));
        try {
            itemRepository.saveAndFlush(item);
        } catch (DataIntegrityViolationException exception) {
            throw duplicateItem(trioId, request.postulationId());
        }

        if (postulation.getState() == PostulationState.PRESELECTED) {
            changeState(
                    postulation,
                    PostulationState.IN_TRIO,
                    "Incorporación a la terna " + trioId
            );
        }
        return toItemResponse(item);
    }

    public TrioItemResponse findItemById(Long id) {
        return toItemResponse(findItem(id));
    }

    @Transactional
    public TrioItemResponse updateItem(Long id, UpdateTrioItemRequest request) {
        TrioItem item = findItem(id);
        item.setScore(request.score());
        item.setComment(trimToNull(request.comment()));
        return toItemResponse(itemRepository.saveAndFlush(item));
    }

    @Transactional
    public void removeItem(Long id) {
        TrioItem item = findItem(id);
        Long postulationId = item.getPostulation().getId();
        Long trioId = item.getTrio().getId();
        itemRepository.delete(item);
        itemRepository.flush();
        resetStateIfNoLongerInTrio(postulationId, trioId);
    }

    private void resetStateIfNoLongerInTrio(Long postulationId, Long removedTrioId) {
        if (itemRepository.countByPostulationId(postulationId) > 0) {
            return;
        }
        Postulation postulation = postulationRepository.findDetailedByIdForUpdate(postulationId)
                .orElseThrow(() -> postulationNotFound(postulationId));
        if (postulation.getState() == PostulationState.IN_TRIO) {
            changeState(
                    postulation,
                    PostulationState.PRESELECTED,
                    "Retiro de la terna " + removedTrioId
            );
        }
    }

    private void changeState(Postulation postulation, PostulationState target, String motive) {
        PostulationState current = postulation.getState();
        postulation.setState(target);
        postulationRepository.saveAndFlush(postulation);

        StateTransition transition = new StateTransition();
        transition.setPostulation(postulation);
        transition.setStateFrom(current);
        transition.setStateTo(target);
        transition.setMotive(motive);
        transitionRepository.saveAndFlush(transition);
    }

    private TrioResponse toResponse(Trio trio) {
        List<TrioItemResponse> items = itemRepository.findByTrioIdOrderByScoreDescIdAsc(trio.getId())
                .stream()
                .map(this::toItemResponse)
                .toList();
        return new TrioResponse(
                trio.getId(),
                trio.getCallForApplication().getId(),
                trio.getCallForApplication().getTitle(),
                trio.getGenerationDate(),
                trio.getComments(),
                items.size(),
                items.size() == MAX_MEMBERS,
                items
        );
    }

    private TrioItemResponse toItemResponse(TrioItem item) {
        Postulation postulation = item.getPostulation();
        Resume resume = postulation.getResume();
        Candidate candidate = resume.getCandidate();
        return new TrioItemResponse(
                item.getId(),
                item.getTrio().getId(),
                postulation.getId(),
                candidate.getId(),
                fullName(candidate),
                resume.getId(),
                postulation.getState().apiValue(),
                item.getScore(),
                item.getComment()
        );
    }

    private Trio findTrio(Long id) {
        return trioRepository.findDetailedById(id).orElseThrow(() -> trioNotFound(id));
    }

    private TrioItem findItem(Long id) {
        return itemRepository.findDetailedById(id)
                .orElseThrow(() -> new RecruitmentNotFoundException(
                        "No existe el integrante de terna con identificador " + id
                ));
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

    private RecruitmentNotFoundException trioNotFound(Long id) {
        return new RecruitmentNotFoundException("No existe la terna con identificador " + id);
    }

    private RecruitmentNotFoundException postulationNotFound(Long id) {
        return new RecruitmentNotFoundException("No existe la postulación con identificador " + id);
    }

    private RecruitmentConflictException duplicateItem(Long trioId, Long postulationId) {
        return new RecruitmentConflictException(
                "La postulación " + postulationId + " ya pertenece a la terna " + trioId
        );
    }
}
