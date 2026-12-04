package edu.upc.sistemas.edututor.shared.infrastructure.time;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

/**
 * Reloj del sistema en hora de Lima. Se inyecta en los servicios para que las reglas
 * que dependen de la fecha actual se puedan probar con un reloj fijo.
 */
@Configuration
public class ClockConfig {

    public static final ZoneId ZONA_LIMA = ZoneId.of("America/Lima");

    @Bean
    Clock clock() {
        return Clock.system(ZONA_LIMA);
    }
}
