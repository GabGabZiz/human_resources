package bo.ucb.rrhh.reclutamiento.recruitment.application;

import bo.ucb.rrhh.reclutamiento.candidate.domain.Candidate;
import bo.ucb.rrhh.reclutamiento.candidate.domain.AcademicGrade;
import bo.ucb.rrhh.reclutamiento.candidate.domain.AcademicLevel;
import bo.ucb.rrhh.reclutamiento.candidate.domain.EducationType;
import bo.ucb.rrhh.reclutamiento.candidate.domain.ProfessionalExperience;
import bo.ucb.rrhh.reclutamiento.candidate.domain.Resume;
import bo.ucb.rrhh.reclutamiento.candidate.repository.AcademicGradeRepository;
import bo.ucb.rrhh.reclutamiento.candidate.repository.ProfessionalExperienceRepository;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.TrioItemRequest;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.TrioItemResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.TrioMemberRequest;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.TrioCandidatePreviewResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.CallRequirementResultResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.TrioCriterionResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.TrioCriterionResultResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.TrioPreviewRequest;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.TrioObservationRequest;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.TrioObservationResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.TrioRequest;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.TrioResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.UpdateTrioItemRequest;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.CallForApplication;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.CallState;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.EvaluationStatus;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.Postulation;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.PostulationState;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.StateTransition;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.Trio;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.TrioCriterion;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.TrioItem;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.TrioObservation;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.TrioStatus;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.CallForApplicationRepository;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.CandidateEvaluationRepository;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.PostulationRepository;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.StateTransitionRepository;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.TrioItemRepository;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.TrioCriterionRepository;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.TrioItemCriterionResultRepository;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.TrioObservationRepository;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.TrioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TrioService {

    private static final int MAX_MEMBERS = 3;
    private static final Set<PostulationState> ELIGIBLE_STATES = EnumSet.of(
            PostulationState.PRESELECTED, PostulationState.IN_TRIO
    );

    private final TrioRepository trioRepository;
    private final TrioItemRepository itemRepository;
    private final TrioCriterionRepository criterionRepository;
    private final TrioItemCriterionResultRepository resultRepository;
    private final TrioObservationRepository observationRepository;
    private final CallForApplicationRepository callRepository;
    private final PostulationRepository postulationRepository;
    private final StateTransitionRepository transitionRepository;
    private final CandidateEvaluationRepository evaluationRepository;
    private final ProfileCompletionCalculator completionCalculator;
    private final CallRequirementComplianceCalculator requirementComplianceCalculator;
    private final AcademicGradeRepository academicGradeRepository;
    private final ProfessionalExperienceRepository professionalExperienceRepository;

    @Transactional
    public TrioResponse create(Long callId, TrioRequest request) {
        CallForApplication call = callRepository.findByIdForUpdate(callId)
                .orElseThrow(() -> callNotFound(callId));
        if (call.getState() == CallState.DRAFT) {
            throw new RecruitmentConflictException(
                    "No se puede crear una terna para una convocatoria en borrador"
            );
        }
        validateMinimumEvaluations(callId);

        List<TrioMemberRequest> members = request.members() == null ? List.of() : request.members();
        if (!members.isEmpty() && members.size() != MAX_MEMBERS) {
            throw new InvalidRecruitmentRequestException(
                    "La terna debe estar vacía como borrador o contener exactamente tres postulaciones evaluadas"
            );
        }
        if (members.stream().map(TrioMemberRequest::postulationId).distinct().count() != members.size()) {
            throw new InvalidRecruitmentRequestException("La terna no puede contener postulaciones repetidas");
        }

        Trio trio = new Trio();
        trio.setCallForApplication(call);
        trio.setName(defaultIfBlank(request.name(), "Terna de " + call.getTitle()));
        trio.setStatus(request.status() == null ? TrioStatus.DRAFT : request.status());
        trio.setCreatedBy(trimToNull(request.createdBy()));
        trio.setVersion(1);
        trio.setComments(trimToNull(request.comments()));
        trioRepository.saveAndFlush(trio);

        for (TrioMemberRequest member : members) {
            createItem(trio, member.postulationId(), member.justification());
        }
        validateStatusChange(trio, trio.getStatus());
        return toResponse(trio);
    }

    public List<TrioResponse> findAll() {
        return trioRepository.findAllByOrderByGenerationDateDescIdDesc()
                .stream()
                .map(this::toResponse)
                .toList();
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
        if (request.name() != null) {
            trio.setName(defaultIfBlank(request.name(), trio.getName()));
        }
        if (request.status() != null) {
            validateStatusChange(trio, request.status());
            trio.setStatus(request.status());
        }
        if (request.comments() != null) {
            trio.setComments(trimToNull(request.comments()));
        }
        return toResponse(trioRepository.saveAndFlush(trio));
    }

    public List<TrioCandidatePreviewResponse> preview(Long callId, TrioPreviewRequest request) {
        if (!callRepository.existsById(callId)) {
            throw callNotFound(callId);
        }
        validateMinimumEvaluations(callId);
        return request.postulationIds().stream()
                .distinct()
                .filter(postulationId -> evaluationRepository
                        .findByPostulationIdAndStatus(postulationId, EvaluationStatus.COMPLETED)
                        .isPresent())
                .map(postulationId -> {
                    Postulation postulation = postulationRepository.findDetailedById(postulationId)
                            .orElseThrow(() -> postulationNotFound(postulationId));
                    if (!postulation.getCallForApplication().getId().equals(callId)) {
                        throw new RecruitmentConflictException(
                                "La postulación " + postulationId + " no pertenece a la convocatoria " + callId
                        );
                    }
                    if (postulation.getState() != PostulationState.PRESELECTED
                            && postulation.getState() != PostulationState.IN_TRIO) {
                        throw new RecruitmentConflictException(
                                "La postulación " + postulationId + " no es elegible para una terna"
                        );
                    }
                    Candidate candidate = postulation.getResume().getCandidate();
                    Long resumeId = postulation.getResume().getId();
                    List<AcademicGrade> grades = academicGradeRepository
                            .findByResumeIdOrderByGraduationDateDesc(resumeId);
                    BigDecimal experienceYears = calculateExperienceYears(
                            professionalExperienceRepository.findByResumeIdOrderByStartDateDesc(resumeId)
                    );
                    CallRequirementComplianceCalculator.ComplianceResult requirementCompliance =
                            requirementComplianceCalculator.calculate(postulation);
                    AcademicLevel highestLevel = grades.stream()
                            .filter(grade -> grade.getEducationType() == EducationType.FORMAL_DEGREE)
                            .map(AcademicGrade::getAcademicLevel)
                            .filter(java.util.Objects::nonNull)
                            .max(Comparator.comparingInt(Enum::ordinal))
                            .orElse(null);
                    List<EducationType> educationTypes = new ArrayList<>(grades.stream()
                            .map(AcademicGrade::getEducationType)
                            .filter(java.util.Objects::nonNull)
                            .collect(java.util.stream.Collectors.toCollection(LinkedHashSet::new)));
                    return new TrioCandidatePreviewResponse(
                            postulation.getId(),
                            candidate.getId(),
                            fullName(candidate),
                            resumeId,
                            requirementCompliance.percentage(),
                            completionCalculator.calculateDefaultTotal(postulation),
                            requirementCompliance.percentage(),
                            requirementCompliance.mandatoryRequirementsMet(),
                            requirementCompliance.requirements().stream()
                                    .map(this::toRequirementResultResponse).toList(),
                            List.of(),
                            highestLevel,
                            educationTypes,
                            grades.stream().limit(2).map(AcademicGrade::getTitle)
                                    .reduce((left, right) -> left + " · " + right).orElse("Sin formación registrada"),
                            experienceYears,
                            candidate.getAvailability(),
                            candidate.getAvailableFrom()
                    );
                })
                .sorted(Comparator
                        .comparing(TrioCandidatePreviewResponse::requirementCompliancePercentage,
                                Comparator.reverseOrder())
                        .thenComparing(TrioCandidatePreviewResponse::postulationId))
                .toList();
    }

    private BigDecimal calculateExperienceYears(List<ProfessionalExperience> experiences) {
        LocalDate today = LocalDate.now(ZoneId.of("America/La_Paz"));
        List<DateInterval> intervals = experiences.stream()
                .filter(experience -> experience.getStartDate() != null)
                .map(experience -> new DateInterval(
                        experience.getStartDate(),
                        experience.getEndDate() == null || experience.getEndDate().isAfter(today)
                                ? today : experience.getEndDate()
                ))
                .filter(interval -> !interval.end().isBefore(interval.start()))
                .sorted(Comparator.comparing(DateInterval::start))
                .toList();
        if (intervals.isEmpty()) return BigDecimal.ZERO.setScale(1);

        long days = 0;
        LocalDate currentStart = intervals.get(0).start();
        LocalDate currentEnd = intervals.get(0).end();
        for (DateInterval interval : intervals.subList(1, intervals.size())) {
            if (!interval.start().isAfter(currentEnd.plusDays(1))) {
                if (interval.end().isAfter(currentEnd)) currentEnd = interval.end();
            } else {
                days += ChronoUnit.DAYS.between(currentStart, currentEnd.plusDays(1));
                currentStart = interval.start();
                currentEnd = interval.end();
            }
        }
        days += ChronoUnit.DAYS.between(currentStart, currentEnd.plusDays(1));
        return BigDecimal.valueOf(days)
                .divide(new BigDecimal("365.2425"), 1, RoundingMode.HALF_UP);
    }

    private record DateInterval(LocalDate start, LocalDate end) {
    }

    @Transactional
    public TrioObservationResponse addObservation(Long trioId, TrioObservationRequest request) {
        Trio trio = trioRepository.findDetailedByIdForUpdate(trioId)
                .orElseThrow(() -> trioNotFound(trioId));
        TrioObservation observation = new TrioObservation();
        observation.setTrio(trio);
        observation.setAuthor(request.author().trim());
        observation.setText(request.text().trim());
        return toObservationResponse(observationRepository.saveAndFlush(observation));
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
        return toItemResponse(createItem(trio, request.postulationId(), request.comment()));
    }

    private TrioItem createItem(Trio trio, Long postulationId, String comment) {
        Long trioId = trio.getId();
        if (itemRepository.countByTrioId(trioId) >= MAX_MEMBERS) {
            throw new RecruitmentConflictException("La terna " + trioId + " ya tiene tres integrantes");
        }

        Postulation postulation = postulationRepository.findDetailedByIdForUpdate(postulationId)
                .orElseThrow(() -> postulationNotFound(postulationId));
        if (!postulation.getCallForApplication().getId().equals(trio.getCallForApplication().getId())) {
            throw new RecruitmentConflictException(
                    "La postulación " + postulationId
                            + " no pertenece a la convocatoria de la terna " + trioId
            );
        }
        if (postulation.getState() != PostulationState.PRESELECTED
                && postulation.getState() != PostulationState.IN_TRIO) {
            throw new RecruitmentConflictException(
                    "La postulación " + postulationId
                            + " debe estar preselected o in_trio para incorporarse a una terna"
            );
        }
        requireCompletedEvaluation(postulationId);
        if (itemRepository.existsByTrioIdAndPostulationId(trioId, postulationId)) {
            throw duplicateItem(trioId, postulationId);
        }

        TrioItem item = new TrioItem();
        item.setTrio(trio);
        item.setPostulation(postulation);
        item.setScore(BigDecimal.ZERO.setScale(2));
        item.setComment(trimToNull(comment));
        try {
            itemRepository.saveAndFlush(item);
        } catch (DataIntegrityViolationException exception) {
            throw duplicateItem(trioId, postulationId);
        }

        recalculateItem(item);

        if (postulation.getState() == PostulationState.PRESELECTED) {
            changeState(
                    postulation,
                    PostulationState.IN_TRIO,
                    "Incorporación a la terna " + trioId
            );
        }
        return item;
    }

    public TrioItemResponse findItemById(Long id) {
        return toItemResponse(findItem(id));
    }

    @Transactional
    public TrioItemResponse updateItem(Long id, UpdateTrioItemRequest request) {
        TrioItem item = findItem(id);
        item.setComment(trimToNull(request.comment()));
        itemRepository.saveAndFlush(item);
        recalculateItem(item);
        return toItemResponse(item);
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

    private void recalculateItem(TrioItem item) {
        resultRepository.deleteAllByTrioItemId(item.getId());
        resultRepository.flush();
        item.setProfileCompletionPercentage(completionCalculator.calculateDefaultTotal(item.getPostulation()));
        CallRequirementComplianceCalculator.ComplianceResult compliance =
                requirementComplianceCalculator.calculate(item.getPostulation());
        item.setScore(compliance.percentage());
        item.setRequirementCompliancePercentage(compliance.percentage());
        item.setMandatoryRequirementsMet(compliance.mandatoryRequirementsMet());
        itemRepository.saveAndFlush(item);
    }

    @Transactional
    public void recalculateForPostulation(Long postulationId) {
        itemRepository.findByPostulationId(postulationId).forEach(this::recalculateItem);
    }


    private void validateMinimumEvaluations(Long callId) {
        long completed = evaluationRepository.countEligibleByCallAndStatus(
                callId, EvaluationStatus.COMPLETED, ELIGIBLE_STATES
        );
        if (completed < MAX_MEMBERS) {
            throw new RecruitmentConflictException(
                    "Se necesitan al menos tres postulaciones preseleccionadas con evaluación completada "
                            + "para crear una terna. Evaluaciones disponibles: " + completed
            );
        }
    }

    private void requireCompletedEvaluation(Long postulationId) {
        if (evaluationRepository.findByPostulationIdAndStatus(
                postulationId, EvaluationStatus.COMPLETED
        ).isEmpty()) {
            throw new RecruitmentConflictException(
                    "La postulación " + postulationId
                            + " debe tener una evaluación completada para incorporarse a una terna"
            );
        }
    }

    private void validateStatusChange(Trio trio, TrioStatus target) {
        if (target == TrioStatus.SUBMITTED && itemRepository.countByTrioId(trio.getId()) != MAX_MEMBERS) {
            throw new RecruitmentConflictException("La terna debe tener tres integrantes antes de enviarse a revisión");
        }
        TrioStatus current = trio.getStatus();
        if (current == target) {
            return;
        }
        boolean allowed = switch (current) {
            case DRAFT -> target == TrioStatus.SUBMITTED;
            case SUBMITTED -> target == TrioStatus.APPROVED || target == TrioStatus.OBSERVED;
            case OBSERVED -> target == TrioStatus.SUBMITTED;
            case APPROVED -> false;
        };
        if (!allowed) {
            throw new RecruitmentConflictException(
                    "No se puede cambiar la terna de " + current.apiValue() + " a " + target.apiValue()
            );
        }
    }

    private TrioResponse toResponse(Trio trio) {
        List<TrioCriterionResponse> criteria = criterionRepository.findByTrioIdOrderByIdAsc(trio.getId())
                .stream()
                .map(criterion -> new TrioCriterionResponse(
                        criterion.getId(), criterion.getArea(), criterion.getLabel(), criterion.getWeight()
                ))
                .toList();
        List<TrioItemResponse> items = itemRepository.findByTrioIdOrderByScoreDescIdAsc(trio.getId())
                .stream()
                .map(this::toItemResponse)
                .toList();
        List<TrioObservationResponse> observations = observationRepository
                .findByTrioIdOrderByCreatedAtDescIdDesc(trio.getId())
                .stream()
                .map(this::toObservationResponse)
                .toList();
        return new TrioResponse(
                trio.getId(),
                trio.getCallForApplication().getId(),
                trio.getCallForApplication().getTitle(),
                trio.getName(),
                trio.getStatus(),
                trio.getCreatedBy(),
                trio.getVersion(),
                trio.getGenerationDate(),
                trio.getComments(),
                trio.getRankingConfiguration() == null ? null : trio.getRankingConfiguration().getId(),
                trio.getRankingConfiguration() == null ? null : trio.getRankingConfiguration().getName(),
                trio.getRankingConfiguration() == null ? null : trio.getRankingConfiguration().getVersion(),
                trio.getRankingConfiguration() == null
                        ? RankingConfigurationService.DEFAULT_STRENGTH_THRESHOLD
                        : trio.getRankingConfiguration().getStrengthThreshold(),
                trio.getRankingConfiguration() == null
                        ? RankingConfigurationService.DEFAULT_WEAKNESS_THRESHOLD
                        : trio.getRankingConfiguration().getWeaknessThreshold(),
                trio.getRankingConfiguration() == null
                        ? RankingConfigurationService.DEFAULT_MINIMUM_COMPLIANCE
                        : trio.getRankingConfiguration().getMinimumCompliancePercentage(),
                items.size(),
                items.size() == MAX_MEMBERS,
                criteria,
                items,
                observations
        );
    }

    private TrioItemResponse toItemResponse(TrioItem item) {
        Postulation postulation = item.getPostulation();
        Resume resume = postulation.getResume();
        Candidate candidate = resume.getCandidate();
        List<TrioCriterionResultResponse> results = resultRepository
                .findByTrioItemIdOrderByCriterionIdAsc(item.getId())
                .stream()
                .map(result -> new TrioCriterionResultResponse(
                        result.getCriterion().getArea(),
                        result.getCriterion().getLabel(),
                        result.getCriterion().getWeight(),
                        result.getCompletionPercentage(),
                        result.getWeightedScore()
                ))
                .toList();
        CallRequirementComplianceCalculator.ComplianceResult currentCompliance =
                requirementComplianceCalculator.calculate(postulation);
        BigDecimal profileCompletion = item.getProfileCompletionPercentage() == null
                ? completionCalculator.calculateDefaultTotal(postulation)
                : item.getProfileCompletionPercentage();
        BigDecimal requirementCompliance = item.getRequirementCompliancePercentage() == null
                ? currentCompliance.percentage()
                : item.getRequirementCompliancePercentage();
        boolean mandatoryMet = item.getMandatoryRequirementsMet() == null
                ? currentCompliance.mandatoryRequirementsMet()
                : item.getMandatoryRequirementsMet();
        return new TrioItemResponse(
                item.getId(),
                item.getTrio().getId(),
                postulation.getId(),
                candidate.getId(),
                fullName(candidate),
                resume.getId(),
                postulation.getState().apiValue(),
                item.getScore(),
                profileCompletion,
                requirementCompliance,
                mandatoryMet,
                item.getComment(),
                results
        );
    }

    private TrioCriterionResultResponse toCriterionResultResponse(
            ProfileCompletionCalculator.AreaResult result
    ) {
        return new TrioCriterionResultResponse(
                result.area(), result.label(), result.weight(),
                result.completionPercentage(), result.weightedScore()
        );
    }

    private CallRequirementResultResponse toRequirementResultResponse(
            CallRequirementComplianceCalculator.RequirementResult result
    ) {
        return new CallRequirementResultResponse(
                result.code(), result.label(), result.required(), result.met(), result.evidence()
        );
    }

    private TrioObservationResponse toObservationResponse(TrioObservation observation) {
        return new TrioObservationResponse(
                observation.getId(), observation.getAuthor(), observation.getText(), observation.getCreatedAt()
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

    private String defaultIfBlank(String value, String defaultValue) {
        String normalized = trimToNull(value);
        return normalized == null ? defaultValue : normalized;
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
