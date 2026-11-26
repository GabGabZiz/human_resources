package bo.ucb.rrhh.reclutamiento.recruitment.application;

import bo.ucb.rrhh.reclutamiento.recruitment.domain.CallState;
import bo.ucb.rrhh.reclutamiento.recruitment.repository.CallForApplicationRepository;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.lang.reflect.Proxy;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class CallDeadlineLifecycleServiceTests {

    private static final ZoneId LA_PAZ = ZoneId.of("America/La_Paz");
    private static final Clock CLOCK = Clock.fixed(
            Instant.parse("2026-11-25T12:00:00Z"),
            LA_PAZ
    );

    private final AtomicReference<Object[]> repositoryArguments = new AtomicReference<>();
    private final CallForApplicationRepository repository = (CallForApplicationRepository) Proxy.newProxyInstance(
            CallForApplicationRepository.class.getClassLoader(),
            new Class<?>[]{CallForApplicationRepository.class},
            (proxy, method, arguments) -> {
                if (method.getName().equals("closeExpiredCalls")) {
                    repositoryArguments.set(arguments);
                    return 3;
                }
                throw new UnsupportedOperationException(method.getName());
            }
    );
    private final CallDeadlineLifecycleService service = new CallDeadlineLifecycleService(repository, CLOCK);

    @Test
    void closesOnlyOpenCallsWhoseDeadlineAlreadyPassed() {
        LocalDate today = LocalDate.of(2026, 11, 25);

        assertThat(service.closeExpiredCalls()).isEqualTo(3);
        assertThat(repositoryArguments.get()).containsExactly(today, CallState.OPEN, CallState.CLOSED);
    }

    @Test
    void reopensClosedCallWhenDeadlineChangesToTodayOrLater() {
        assertThat(service.resolveStateAfterDeadlineEdit(
                CallState.CLOSED,
                LocalDate.of(2026, 11, 20),
                LocalDate.of(2026, 11, 30),
                CallState.CLOSED
        )).isEqualTo(CallState.OPEN);
    }

    @Test
    void keepsClosedCallClosedWhenDeadlineIsUnchangedOrStillExpired() {
        assertThat(service.resolveStateAfterDeadlineEdit(
                CallState.CLOSED,
                LocalDate.of(2026, 11, 20),
                LocalDate.of(2026, 11, 20),
                CallState.CLOSED
        )).isEqualTo(CallState.CLOSED);
        assertThat(service.resolveStateAfterDeadlineEdit(
                CallState.CLOSED,
                LocalDate.of(2026, 11, 20),
                LocalDate.of(2026, 11, 24),
                CallState.CLOSED
        )).isEqualTo(CallState.CLOSED);
    }

    @Test
    void doesNotReopenDraftOrAlreadyOpenCalls() {
        assertThat(service.resolveStateAfterDeadlineEdit(
                CallState.DRAFT,
                LocalDate.of(2026, 11, 20),
                LocalDate.of(2026, 11, 30),
                CallState.DRAFT
        )).isEqualTo(CallState.DRAFT);
        assertThat(service.resolveStateAfterDeadlineEdit(
                CallState.OPEN,
                LocalDate.of(2026, 11, 20),
                LocalDate.of(2026, 11, 30),
                CallState.OPEN
        )).isEqualTo(CallState.OPEN);
    }
}
