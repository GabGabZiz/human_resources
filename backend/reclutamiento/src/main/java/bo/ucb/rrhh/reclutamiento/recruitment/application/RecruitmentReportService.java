package bo.ucb.rrhh.reclutamiento.recruitment.application;

import bo.ucb.rrhh.reclutamiento.candidate.repository.CandidateRepository;
import bo.ucb.rrhh.reclutamiento.candidate.repository.ResumeRepository;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.CallReportResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.DashboardReportResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.DashboardAnalyticsResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.CallForApplication;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.CallState;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.Postulation;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.PostulationState;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.StateTransition;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.AttachedDocumentRepository;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.CallForApplicationRepository;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.PostulationRepository;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.StateTransitionRepository;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.TrioRepository;
import bo.ucb.rrhh.reclutamiento.security.repository.AppUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RecruitmentReportService {

    private final CandidateRepository candidateRepository;
    private final ResumeRepository resumeRepository;
    private final CallForApplicationRepository callRepository;
    private final PostulationRepository postulationRepository;
    private final AttachedDocumentRepository documentRepository;
    private final TrioRepository trioRepository;
    private final StateTransitionRepository transitionRepository;
    private final AppUserRepository userRepository;
    private final ProfileCompletionCalculator completionCalculator;

    private static final List<StageDefinition> STAGES = List.of(
            new StageDefinition("reception", "Entradas", 2, "Mesa de entrada"),
            new StageDefinition("review", "Revisión", 5, "Analista de RR. HH."),
            new StageDefinition("preselection", "Preselección", 7, "Analista de RR. HH."),
            new StageDefinition("trio", "Terna", 5, "Coordinación de RR. HH."),
            new StageDefinition("decision", "Decisión", 3, "Dirección solicitante")
    );

    public DashboardReportResponse dashboard() {
        return new DashboardReportResponse(
                candidateRepository.countByActiveTrue(),
                resumeRepository.count(),
                callRepository.count(),
                callCounts(),
                postulationRepository.count(),
                postulationCounts(null),
                documentRepository.count(),
                trioRepository.count(),
                trioRepository.countCompleteTrios(),
                userRepository.count()
        );
    }

    public DashboardAnalyticsResponse dashboardSummary(Long callId, String period) {
        int periodDays = switch (period) {
            case "30" -> 30;
            case "90" -> 90;
            case "all" -> -1;
            default -> throw new InvalidRecruitmentRequestException("El periodo seleccionado no es válido");
        };
        List<CallForApplication> calls = callRepository.findAllByOrderByPublicationDateDescIdDesc();
        List<DashboardAnalyticsResponse.CallOption> options = calls.stream()
                .map(call -> new DashboardAnalyticsResponse.CallOption(call.getId(), call.getTitle()))
                .toList();
        if (calls.isEmpty()) {
            return new DashboardAnalyticsResponse(options, null);
        }

        CallForApplication selected = callId == null
                ? calls.stream().filter(call -> postulationRepository.countByCallForApplicationId(call.getId()) > 0)
                        .findFirst().orElse(calls.get(0))
                : calls.stream().filter(call -> call.getId().equals(callId)).findFirst()
                        .orElseThrow(() -> new RecruitmentNotFoundException(
                                "No existe la convocatoria con identificador " + callId
                        ));

        OffsetDateTime now = OffsetDateTime.now();
        OffsetDateTime start = periodDays < 0 ? null : now.minusDays(periodDays);
        OffsetDateTime previousStart = periodDays < 0 ? null : start.minusDays(periodDays);
        List<Postulation> all = postulationRepository
                .findByCallForApplicationIdOrderByRegisterDateDesc(selected.getId());
        List<Postulation> current = filterByDate(all, start, now);
        List<Postulation> previous = periodDays < 0 ? List.of() : filterByDate(all, previousStart, start);

        Map<Long, List<StateTransition>> transitions = new HashMap<>();
        Stream.concat(current.stream(), previous.stream()).forEach(postulation -> transitions.put(
                postulation.getId(), transitionRepository.findByPostulationIdOrderByTransitionDateAscIdAsc(
                        postulation.getId()
                )
        ));
        List<Postulation> incomplete = current.stream()
                .filter(postulation -> !documentRepository.existsByPostulationId(postulation.getId()))
                .toList();
        long completeDocuments = current.size() - incomplete.size();
        double compliance = percentage(completeDocuments, current.size());
        List<BigDecimal> profileCompletions = current.stream()
                .map(completionCalculator::calculateDefaultTotal)
                .toList();
        BigDecimal minimumProfileCompletion = RankingConfigurationService.DEFAULT_MINIMUM_COMPLIANCE;
        long candidatesMeetingMinimum = profileCompletions.stream()
                .filter(value -> value.compareTo(minimumProfileCompletion) >= 0)
                .count();
        double candidatesMeetingMinimumPercent = percentage(candidatesMeetingMinimum, current.size());
        double averageProfileCompletion = round(profileCompletions.stream()
                .mapToDouble(BigDecimal::doubleValue)
                .average()
                .orElse(0));

        List<DashboardAnalyticsResponse.StageMetric> stageMetrics = stageMetrics(
                current, transitions, now
        );
        List<DashboardAnalyticsResponse.IncompleteItem> incompleteItems = incomplete.stream()
                .limit(6)
                .map(postulation -> new DashboardAnalyticsResponse.IncompleteItem(
                        postulation.getId(), fullName(postulation), List.of("Documentación de respaldo")
                ))
                .toList();

        DashboardAnalyticsResponse.Metrics metrics = new DashboardAnalyticsResponse.Metrics(
                selected.getId(),
                selected.getTitle(),
                now,
                periodLabel(period),
                current.size(),
                averageProcessDays(current, transitions, now),
                incomplete.size(),
                compliance,
                candidatesMeetingMinimum,
                candidatesMeetingMinimumPercent,
                minimumProfileCompletion.doubleValue(),
                averageProfileCompletion,
                stageMetrics,
                incompleteItems,
                monthlyApplications(current, now),
                stageTimes(current, previous, transitions, now),
                incompleteByStage(incomplete)
        );
        return new DashboardAnalyticsResponse(options, metrics);
    }

    public CallReportResponse callReport(Long callId) {
        CallForApplication call = callRepository.findById(callId)
                .orElseThrow(() -> new RecruitmentNotFoundException(
                        "No existe la convocatoria con identificador " + callId
                ));
        Double average = postulationRepository.averageRulesScoreByCallId(callId);
        return new CallReportResponse(
                call.getId(),
                call.getTitle(),
                call.getState().apiValue(),
                postulationRepository.countByCallForApplicationId(callId),
                postulationCounts(callId),
                average == null ? null : BigDecimal.valueOf(average).setScale(2, RoundingMode.HALF_UP),
                documentRepository.countByPostulationCallForApplicationId(callId),
                trioRepository.countByCallForApplicationId(callId),
                trioRepository.countCompleteTriosByCallId(callId)
        );
    }

    private Map<String, Long> callCounts() {
        Map<String, Long> counts = new LinkedHashMap<>();
        for (CallState state : CallState.values()) {
            counts.put(state.apiValue(), callRepository.countByState(state));
        }
        return counts;
    }

    private List<Postulation> filterByDate(
            List<Postulation> postulations,
            OffsetDateTime start,
            OffsetDateTime end
    ) {
        return postulations.stream()
                .filter(postulation -> start == null || !postulation.getRegisterDate().isBefore(start))
                .filter(postulation -> end == null || postulation.getRegisterDate().isBefore(end))
                .toList();
    }

    private List<DashboardAnalyticsResponse.StageMetric> stageMetrics(
            List<Postulation> postulations,
            Map<Long, List<StateTransition>> transitions,
            OffsetDateTime now
    ) {
        long total = postulations.size();
        Map<String, Long> funnel = new LinkedHashMap<>();
        funnel.put("reception", total);
        funnel.put("review", postulations.stream().filter(postulation ->
                reachedState(postulation, transitions, PostulationState.IN_REVIEW)).count());
        funnel.put("preselection", postulations.stream().filter(postulation ->
                reachedState(postulation, transitions, PostulationState.PRESELECTED)).count());
        funnel.put("trio", postulations.stream().filter(postulation ->
                reachedState(postulation, transitions, PostulationState.IN_TRIO)).count());
        funnel.put("decision", postulations.stream().filter(postulation ->
                isTerminal(postulation.getState())).count());

        return STAGES.stream().map(stage -> {
            List<Postulation> active = postulations.stream()
                    .filter(postulation -> stage.code().equals(stageForState(postulation.getState())))
                    .toList();
            double averageDays = active.stream().mapToDouble(postulation -> ageInCurrentStage(
                    postulation, transitions.getOrDefault(postulation.getId(), List.of()), now
            )).average().orElse(0);
            long overdue = active.stream().filter(postulation -> ageInCurrentStage(
                    postulation, transitions.getOrDefault(postulation.getId(), List.of()), now
            ) > stage.overdueDays()).count();
            long count = funnel.get(stage.code());
            return new DashboardAnalyticsResponse.StageMetric(
                    stage.code(), stage.label(), count, percentage(count, total),
                    round(averageDays), overdue, stage.responsible()
            );
        }).toList();
    }

    private List<DashboardAnalyticsResponse.CountPoint> monthlyApplications(
            List<Postulation> postulations,
            OffsetDateTime now
    ) {
        Map<YearMonth, Long> counts = postulations.stream().collect(Collectors.groupingBy(
                postulation -> YearMonth.from(postulation.getReceptionDate()), Collectors.counting()
        ));
        YearMonth currentMonth = YearMonth.from(now);
        List<DashboardAnalyticsResponse.CountPoint> result = new ArrayList<>();
        for (int offset = 5; offset >= 0; offset--) {
            YearMonth month = currentMonth.minusMonths(offset);
            result.add(new DashboardAnalyticsResponse.CountPoint(monthLabel(month), counts.getOrDefault(month, 0L)));
        }
        return result;
    }

    private List<DashboardAnalyticsResponse.StageTime> stageTimes(
            List<Postulation> current,
            List<Postulation> previous,
            Map<Long, List<StateTransition>> transitions,
            OffsetDateTime now
    ) {
        return STAGES.stream().map(stage -> new DashboardAnalyticsResponse.StageTime(
                stage.label(),
                averageStageAge(current, stage.code(), transitions, now),
                averageStageAge(previous, stage.code(), transitions, now)
        )).toList();
    }

    private double averageStageAge(
            List<Postulation> postulations,
            String stage,
            Map<Long, List<StateTransition>> transitions,
            OffsetDateTime now
    ) {
        return round(postulations.stream()
                .filter(postulation -> stage.equals(stageForState(postulation.getState())))
                .mapToDouble(postulation -> ageInCurrentStage(
                        postulation, transitions.getOrDefault(postulation.getId(), List.of()), now
                ))
                .average().orElse(0));
    }

    private List<DashboardAnalyticsResponse.CountPoint> incompleteByStage(List<Postulation> incomplete) {
        return STAGES.stream().map(stage -> new DashboardAnalyticsResponse.CountPoint(
                stage.label(), incomplete.stream().filter(postulation ->
                        stage.code().equals(stageForState(postulation.getState()))).count()
        )).toList();
    }

    private double averageProcessDays(
            List<Postulation> postulations,
            Map<Long, List<StateTransition>> transitions,
            OffsetDateTime now
    ) {
        return round(postulations.stream().mapToDouble(postulation -> {
            List<StateTransition> history = transitions.getOrDefault(postulation.getId(), List.of());
            OffsetDateTime end = isTerminal(postulation.getState()) && !history.isEmpty()
                    ? history.get(history.size() - 1).getTransitionDate()
                    : now;
            return daysBetween(postulation.getRegisterDate(), end);
        }).average().orElse(0));
    }

    private double ageInCurrentStage(
            Postulation postulation,
            List<StateTransition> transitions,
            OffsetDateTime now
    ) {
        OffsetDateTime start = transitions.isEmpty()
                ? postulation.getRegisterDate()
                : transitions.get(transitions.size() - 1).getTransitionDate();
        return daysBetween(start, now);
    }

    private String stageForState(PostulationState state) {
        return switch (state) {
            case RECEIVED -> "reception";
            case IN_REVIEW, OBSERVED -> "review";
            case PRESELECTED -> "preselection";
            case IN_TRIO -> "trio";
            case APPROVED, REJECTED, CLOSED -> "decision";
        };
    }

    private boolean reachedState(
            Postulation postulation,
            Map<Long, List<StateTransition>> transitions,
            PostulationState state
    ) {
        if (postulation.getState() == state) {
            return true;
        }
        return transitions.getOrDefault(postulation.getId(), List.of()).stream()
                .anyMatch(transition -> transition.getStateTo() == state);
    }

    private boolean isTerminal(PostulationState state) {
        return state == PostulationState.APPROVED
                || state == PostulationState.REJECTED
                || state == PostulationState.CLOSED;
    }

    private String fullName(Postulation postulation) {
        var candidate = postulation.getResume().getCandidate();
        return Stream.of(candidate.getNames(), candidate.getFirstLastName(), candidate.getSecondLastName())
                .filter(value -> value != null && !value.isBlank())
                .map(String::trim)
                .reduce((left, right) -> left + " " + right)
                .orElse("");
    }

    private String periodLabel(String period) {
        return switch (period) {
            case "30" -> "Últimos 30 días";
            case "90" -> "Últimos 90 días";
            default -> "Todo el proceso";
        };
    }

    private String monthLabel(YearMonth month) {
        return switch (month.getMonth()) {
            case JANUARY -> "Ene";
            case FEBRUARY -> "Feb";
            case MARCH -> "Mar";
            case APRIL -> "Abr";
            case MAY -> "May";
            case JUNE -> "Jun";
            case JULY -> "Jul";
            case AUGUST -> "Ago";
            case SEPTEMBER -> "Sep";
            case OCTOBER -> "Oct";
            case NOVEMBER -> "Nov";
            case DECEMBER -> "Dic";
        };
    }

    private double percentage(long value, long total) {
        return total == 0 ? 0 : round(value * 100.0 / total);
    }

    private double daysBetween(OffsetDateTime start, OffsetDateTime end) {
        return Math.max(0, Duration.between(start, end).toMinutes() / 1440.0);
    }

    private double round(double value) {
        return BigDecimal.valueOf(value).setScale(1, RoundingMode.HALF_UP).doubleValue();
    }

    private Map<String, Long> postulationCounts(Long callId) {
        Map<String, Long> counts = new LinkedHashMap<>();
        for (PostulationState state : PostulationState.values()) {
            long count = callId == null
                    ? postulationRepository.countByState(state)
                    : postulationRepository.countByCallForApplicationIdAndState(callId, state);
            counts.put(state.apiValue(), count);
        }
        return counts;
    }

    private record StageDefinition(String code, String label, int overdueDays, String responsible) {
    }
}
