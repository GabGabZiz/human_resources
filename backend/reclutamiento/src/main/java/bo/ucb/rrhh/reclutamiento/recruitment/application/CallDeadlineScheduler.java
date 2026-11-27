package bo.ucb.rrhh.reclutamiento.recruitment.application;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class CallDeadlineScheduler {

    private final CallDeadlineLifecycleService lifecycleService;

    @Scheduled(
            cron = "${app.scheduling.call-deadline-cron:0 0 0 * * *}",
            zone = "${app.time-zone:America/La_Paz}"
    )
    public void closeExpiredCallsAtMidnight() {
        closeExpiredCalls("ejecución programada de medianoche");
    }

    @EventListener(ApplicationReadyEvent.class)
    public void closeExpiredCallsAfterStartup() {
        closeExpiredCalls("inicio de la aplicación");
    }

    private void closeExpiredCalls(String trigger) {
        int closed = lifecycleService.closeExpiredCalls();
        if (closed > 0) {
            log.info("Se cerraron {} convocatorias vencidas durante {}", closed, trigger);
        } else {
            log.debug("No se encontraron convocatorias vencidas durante {}", trigger);
        }
    }
}
