package com.mkowalik.rentcar.dto;

import java.time.LocalDateTime;

public record ReservationResponse(
    Long id,
    Long customerId,
    Long carId,
    LocalDateTime startTime,
    int days)
{}
