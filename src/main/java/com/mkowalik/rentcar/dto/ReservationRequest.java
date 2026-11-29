package com.mkowalik.rentcar.dto;

import java.time.LocalDateTime;

import com.mkowalik.rentcar.model.CarType;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record ReservationRequest(    
    @NotNull Long customerId,
    @NotNull CarType type,
    @NotNull LocalDateTime startTime,
    @Positive int days)
{}
