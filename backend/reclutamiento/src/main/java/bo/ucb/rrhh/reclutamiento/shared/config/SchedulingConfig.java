package bo.ucb.rrhh.reclutamiento.shared.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.time.Clock;
import java.time.ZoneId;

@Configuration
@EnableScheduling
public class SchedulingConfig {

    @Bean
    Clock applicationClock(@Value("${app.time-zone:America/La_Paz}") String timeZone) {
        return Clock.system(ZoneId.of(timeZone));
    }
}
