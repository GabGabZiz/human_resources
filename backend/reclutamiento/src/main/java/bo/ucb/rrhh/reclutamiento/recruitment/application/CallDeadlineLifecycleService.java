package bo.ucb.rrhh.reclutamiento.recruitment.application;

import bo.ucb.rrhh.reclutamiento.recruitment.domain.CallState;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.CallForApplicationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class CallDeadlineLifecycleService {

    private final CallForApplicationRepository callRepository;
    private final Clock applicationClock;

    @Transactional
    public int closeExpiredCalls() {
        return closeExpiredCalls(LocalDate.now(applicationClock));
    }

    @Transactional
    int closeExpiredCalls(LocalDate today) {
        return callRepository.closeExpiredCalls(today, CallState.OPEN, CallState.CLOSED);
    }

    public CallState resolveStateAfterDeadlineEdit(
            CallState currentState,
            LocalDate currentDeadline,
            LocalDate newDeadline,
            CallState requestedState
    ) {
        boolean deadlineChangedToActiveDate = !newDeadline.equals(currentDeadline)
                && !newDeadline.isBefore(LocalDate.now(applicationClock));
        if (currentState == CallState.CLOSED && deadlineChangedToActiveDate) {
            return CallState.OPEN;
        }
        return requestedState;
    }
}
