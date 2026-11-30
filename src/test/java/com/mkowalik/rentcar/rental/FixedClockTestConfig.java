package com.mkowalik.rentcar.rental;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/**
 * Replaces the system clock with a fixed one, so "now" is the same in every test
 * run. {@code @Primary} makes Spring pick this bean over the one in ClockConfig.
 */
@TestConfiguration
public class FixedClockTestConfig {

    public static final ZoneId ZONE = ZoneOffset.UTC;
    public static final LocalDateTime NOW = LocalDateTime.of(2030, 1, 1, 10, 0);

    @Bean
    @Primary
    public Clock fixedClock() {
        Instant instant = NOW.atZone(ZONE).toInstant();
        return Clock.fixed(instant, ZONE);
    }
}
