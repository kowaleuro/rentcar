package com.mkowalik.rentcar.dto;

import java.time.LocalDateTime;

import org.springframework.format.annotation.DateTimeFormat;

public record ReservationResponse(
    Long id,
    Long customerId,
    Long carId,
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTime,
    int days)
{}
