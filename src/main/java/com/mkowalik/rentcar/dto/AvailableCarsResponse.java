package com.mkowalik.rentcar.dto;

import java.util.List;

import com.mkowalik.rentcar.model.Car;
import com.mkowalik.rentcar.model.CarType;

public record AvailableCarsResponse(
    CarType type,
    List <CarSummary> cars
) {
    public static AvailableCarsResponse of(CarType type, List<Car> cars) {
        List<CarSummary> items = cars.stream().map(CarSummary::from).toList();
        return new AvailableCarsResponse(type, items);
}   
}
