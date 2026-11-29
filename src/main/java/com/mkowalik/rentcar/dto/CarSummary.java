package com.mkowalik.rentcar.dto;

import com.mkowalik.rentcar.model.Car;

public record CarSummary(
    Long carId
) {
    public static CarSummary from(Car car) {
        return new CarSummary(car.getId());
    }
}
