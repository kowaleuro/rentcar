package com.mkowalik.rentcar.config;

import java.util.ArrayList;
import java.util.List;

import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.mkowalik.rentcar.model.Car;
import com.mkowalik.rentcar.model.CarType;
import com.mkowalik.rentcar.repository.CarRepository;

/**
 * Creates the fleet at startup from {@link FleetProperties}.
 * <p>
 * The limit on cars per type ("the number of cars of each type is limited") is simply
 * the number of {@link Car} rows of that type, so seeding is the single place where
 * that limit is defined. Seeding is skipped if cars already exist, so it is safe
 * against a persistent database as well as the default in-memory one.
 */
@Configuration
@EnableConfigurationProperties(FleetProperties.class)
public class FleetConfig {

    @Bean
    public ApplicationRunner fleetDataLoader(FleetProperties fleet, CarRepository cars) {
        return args -> {
            if (cars.count() > 0) {
                return;
            }
            List<Car> seeded = new ArrayList<>();
            for (CarType type : CarType.values()) {
                for (int i = 0; i < fleet.capacityOf(type); i++) {
                    Car car = new Car();
                    car.setType(type);
                    seeded.add(car);
                }
            }
            cars.saveAll(seeded);
        };
    }
}
