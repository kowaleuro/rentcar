package com.mkowalik.rentcar.config;

import java.util.EnumMap;
import java.util.Map;

import org.springframework.boot.context.properties.ConfigurationProperties;

import com.mkowalik.rentcar.model.CarType;

/**
 * Number of cars of each type in the fleet, bound from {@code rental.fleet.capacity.*}.
 * <p>
 * Every {@link CarType} must be configured with a non-negative count; a missing or
 * negative value fails application startup instead of silently producing an empty type.
 */
@ConfigurationProperties(prefix = "rental.fleet")
public record FleetProperties(Map<CarType, Integer> capacity) {

    public FleetProperties {
        if (capacity == null) {
            throw new IllegalArgumentException("rental.fleet.capacity must be configured");
        }
        for (CarType type : CarType.values()) {
            Integer count = capacity.get(type);
            if (count == null) {
                throw new IllegalArgumentException(
                        "rental.fleet.capacity." + type.name().toLowerCase() + " is missing");
            }
            if (count < 0) {
                throw new IllegalArgumentException(
                        "rental.fleet.capacity." + type.name().toLowerCase() + " must be >= 0, was " + count);
            }
        }
        capacity = Map.copyOf(new EnumMap<>(capacity));
    }

    public int capacityOf(CarType type) {
        return capacity.get(type);
    }
}
