package bo.ucb.rrhh.reclutamiento.recruitment.application;

import bo.ucb.rrhh.reclutamiento.candidate.repository.CandidateRepository;
import bo.ucb.rrhh.reclutamiento.candidate.repository.ResumeRepository;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.CallReportResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.api.dto.DashboardReportResponse;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.CallForApplication;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.CallState;
import bo.ucb.rrhh.reclutamiento.recruitment.domain.PostulationState;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.AttachedDocumentRepository;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.CallForApplicationRepository;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.PostulationRepository;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.TrioRepository;
import bo.ucb.rrhh.reclutamiento.security.repository.AppUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.Map;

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
    private final AppUserRepository userRepository;

    public DashboardReportResponse dashboard() {
        return new DashboardReportResponse(
                candidateRepository.count(),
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
}
