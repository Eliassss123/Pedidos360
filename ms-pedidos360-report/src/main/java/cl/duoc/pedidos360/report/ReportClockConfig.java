package cl.duoc.pedidos360.report;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class ReportClockConfig {
    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
