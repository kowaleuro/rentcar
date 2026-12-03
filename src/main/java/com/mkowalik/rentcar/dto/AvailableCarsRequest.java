package com.mkowalik.rentcar.dto;

import java.time.LocalDateTime;

import org.springframework.format.annotation.DateTimeFormat;

import com.mkowalik.rentcar.model.CarType;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record AvailableCarsRequest(
    @NotNull CarType type,
    @NotNull @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startTime,
    @NotNull @Positive int days
) {}
