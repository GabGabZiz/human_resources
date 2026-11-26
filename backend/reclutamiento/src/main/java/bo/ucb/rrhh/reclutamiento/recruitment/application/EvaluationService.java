package bo.ucb.rrhh.reclutamiento.recruitment.application;

import bo.ucb.rrhh.reclutamiento.candidate.domain.Candidate;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.CandidateEvaluationResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.EvaluationCriterionResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.EvaluationsResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.UpdateEvaluationRequest;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.CandidateEvaluation;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.EvaluationCriterion;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.EvaluationScore;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.EvaluationStatus;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.Postulation;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.PostulationState;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.CandidateEvaluationRepository;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.EvaluationCriterionRepository;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.EvaluationScoreRepository;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.PostulationRepository;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.TrioItemRepository;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.TrioStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EvaluationService {

    private static final Set<PostulationState> EVALUABLE_STATES = EnumSet.of(
            PostulationState.IN_REVIEW,
            PostulationState.OBSERVED,
            PostulationState.PRESELECTED,
            PostulationState.IN_TRIO
    );
    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100.00");

    private final EvaluationCriterionRepository criterionRepository;
    private final CandidateEvaluationRepository evaluationRepository;
    private final EvaluationScoreRepository scoreRepository;
    private final PostulationRepository postulationRepository;
    private final ProfileCompletionCalculator completionCalculator;
    private final CallRequirementComplianceCalculator requirementComplianceCalculator;
    private final TrioItemRepository trioItemRepository;
    private final TrioService trioService;

    public EvaluationsResponse findAll() {
        List<EvaluationCriterion> criteria = criterionRepository.findAllByOrderByDisplayOrderAsc();
        List<Postulation> postulations = postulationRepository
                .findByStateInOrderByCallForApplicationIdAscRegisterDateAsc(EVALUABLE_STATES);
        Map<Long, CandidateEvaluation> evaluations = evaluationRepository.findAllByOrderByUpdatedAtDesc()
                .stream()
                .collect(Collectors.toMap(CandidateEvaluation::getPostulationId, value -> value));
        Map<Long, Integer> ranks = ranksByPostulation(postulations, evaluations);

        List<CandidateEvaluationResponse> responses = postulations.stream()
                .map(postulation -> toResponse(
                        postulation,
                        evaluations.get(postulation.getId()),
                        criteria,
                        ranks.get(postulation.getId())
                ))
                .sorted(Comparator
                        .comparing(CandidateEvaluationResponse::callTitle)
                        .thenComparing(response -> response.rank() == null ? Integer.MAX_VALUE : response.rank())
                        .thenComparing(CandidateEvaluationResponse::candidateName))
                .toList();
        return new EvaluationsResponse(
                criteria.stream().map(this::toCriterionResponse).toList(),
                responses,
                responses.size()
        );
    }

    @Transactional
    public CandidateEvaluationResponse update(Long postulationId, UpdateEvaluationRequest request) {
        Postulation postulation = postulationRepository.findDetailedByIdForUpdate(postulationId)
                .orElseThrow(() -> new RecruitmentNotFoundException(
                        "No existe la postulación con identificador " + postulationId
                ));
        if (!EVALUABLE_STATES.contains(postulation.getState())) {
            throw new RecruitmentConflictException(
                    "La postulación " + postulationId + " no se encuentra en una etapa evaluable"
            );
        }
        if (trioItemRepository.existsByPostulationIdAndTrioStatus(postulationId, TrioStatus.APPROVED)) {
            throw new RecruitmentConflictException(
                    "La evaluación no puede modificarse porque la postulación pertenece a una terna aprobada"
            );
        }
        if (request.status() == EvaluationStatus.DRAFT
                && trioItemRepository.countByPostulationId(postulationId) > 0) {
            throw new RecruitmentConflictException(
                    "Una evaluación utilizada en una terna no puede volver al estado borrador"
            );
        }

        List<EvaluationCriterion> criteria = criterionRepository.findAllByOrderByDisplayOrderAsc();
        validateScores(criteria, request.scores());
        if (request.status() == EvaluationStatus.COMPLETED && trimToNull(request.evaluator()) == null) {
            throw new InvalidRecruitmentRequestException(
                    "El evaluador es obligatorio para completar la evaluación"
            );
        }

        CandidateEvaluation evaluation = evaluationRepository.findById(postulationId)
                .orElseGet(() -> {
                    CandidateEvaluation created = new CandidateEvaluation();
                    created.setPostulation(postulation);
                    return created;
                });
        evaluation.setEvaluator(trimToNull(request.evaluator()));
        evaluation.setComment(trimToNull(request.comment()));
        evaluation.setStatus(request.status());
        evaluation.setTotalScore(calculateTotal(criteria, request.scores()));
        evaluationRepository.saveAndFlush(evaluation);

        scoreRepository.deleteAllByPostulationId(postulationId);
        for (EvaluationCriterion criterion : criteria) {
            EvaluationScore score = new EvaluationScore();
            score.setEvaluation(evaluation);
            score.setCriterionCode(criterion.getCode());
            score.setScore(request.scores().get(criterion.getCode()).setScale(2, RoundingMode.HALF_UP));
            scoreRepository.save(score);
        }
        scoreRepository.flush();

        postulation.setRulesScore(
                request.status() == EvaluationStatus.COMPLETED ? evaluation.getTotalScore() : null
        );
        postulationRepository.saveAndFlush(postulation);
        if (request.status() == EvaluationStatus.COMPLETED) {
            trioService.recalculateForPostulation(postulationId);
        }

        return findAll().evaluations().stream()
                .filter(response -> response.postulationId().equals(postulationId))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("La evaluación guardada no pudo recuperarse"));
    }

    private void validateScores(List<EvaluationCriterion> criteria, Map<String, BigDecimal> scores) {
        Set<String> expected = criteria.stream().map(EvaluationCriterion::getCode).collect(Collectors.toSet());
        if (!scores.keySet().equals(expected)) {
            throw new InvalidRecruitmentRequestException(
                    "Debes registrar una calificación para cada criterio de evaluación"
            );
        }
    }

    private BigDecimal calculateTotal(
            List<EvaluationCriterion> criteria,
            Map<String, BigDecimal> scores
    ) {
        return criteria.stream()
                .map(criterion -> scores.get(criterion.getCode())
                        .multiply(criterion.getWeight())
                        .divide(ONE_HUNDRED, 4, RoundingMode.HALF_UP))
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    private Map<Long, Integer> ranksByPostulation(
            List<Postulation> postulations,
            Map<Long, CandidateEvaluation> evaluations
    ) {
        Map<Long, Integer> ranks = new HashMap<>();
        postulations.stream()
                .filter(postulation -> {
                    CandidateEvaluation evaluation = evaluations.get(postulation.getId());
                    return evaluation != null && evaluation.getStatus() == EvaluationStatus.COMPLETED;
                })
                .collect(Collectors.groupingBy(postulation -> postulation.getCallForApplication().getId()))
                .values()
                .forEach(group -> {
                    List<Postulation> ordered = group.stream()
                            .sorted(Comparator
                                    .comparing((Postulation postulation) ->
                                            evaluations.get(postulation.getId()).getTotalScore())
                                    .reversed()
                                    .thenComparing(Postulation::getId))
                            .toList();
                    for (int index = 0; index < ordered.size(); index++) {
                        ranks.put(ordered.get(index).getId(), index + 1);
                    }
                });
        return ranks;
    }

    private CandidateEvaluationResponse toResponse(
            Postulation postulation,
            CandidateEvaluation evaluation,
            List<EvaluationCriterion> criteria,
            Integer rank
    ) {
        Map<String, BigDecimal> scores = criteria.stream().collect(Collectors.toMap(
                EvaluationCriterion::getCode,
                ignored -> BigDecimal.ZERO.setScale(2),
                (left, right) -> left,
                LinkedHashMap::new
        ));
        if (evaluation != null) {
            scoreRepository.findByEvaluationPostulationId(postulation.getId())
                    .forEach(score -> scores.put(score.getCriterionCode(), score.getScore()));
        }
        Candidate candidate = postulation.getResume().getCandidate();
        CallRequirementComplianceCalculator.ComplianceResult requirementCompliance =
                requirementComplianceCalculator.calculate(postulation);
        return new CandidateEvaluationResponse(
                postulation.getId(),
                postulation.getId(),
                postulation.getCallForApplication().getId(),
                fullName(candidate),
                postulation.getCallForApplication().getTitle(),
                scores,
                evaluation == null ? BigDecimal.ZERO.setScale(2) : evaluation.getTotalScore(),
                completionCalculator.calculateDefaultTotal(postulation),
                requirementCompliance.percentage(),
                requirementCompliance.mandatoryRequirementsMet(),
                rank,
                evaluation == null || evaluation.getComment() == null ? "" : evaluation.getComment(),
                evaluation == null || evaluation.getEvaluator() == null ? "" : evaluation.getEvaluator(),
                evaluation == null ? EvaluationStatus.DRAFT : evaluation.getStatus(),
                evaluation == null ? postulation.getRegisterDate() : evaluation.getUpdatedAt()
        );
    }

    private EvaluationCriterionResponse toCriterionResponse(EvaluationCriterion criterion) {
        return new EvaluationCriterionResponse(
                criterion.getCode(), criterion.getLabel(), criterion.getDescription(), criterion.getWeight()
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
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
