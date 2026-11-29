package com.mkowalik.rentcar.dto;

import java.time.LocalDateTime;

import com.mkowalik.rentcar.model.CarType;

public record AvailableCarsRequest(
    CarType type,
    LocalDateTime starTime,
    int days
) {}
