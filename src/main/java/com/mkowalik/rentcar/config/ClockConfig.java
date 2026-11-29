package com.mkowalik.rentcar.config;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Exposes the system clock as a bean so that code asking "what time is it now?"
 * (e.g. rejecting reservations that start in the past) uses an injected {@link Clock}
 * instead of calling {@code LocalDateTime.now()} directly. Tests can then supply
 * {@code Clock.fixed(...)} and get deterministic results.
 */
@Configuration
public class ClockConfig {

    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }
}
