package com.mkowalik.rentcar.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.mkowalik.rentcar.model.Car;
import com.mkowalik.rentcar.model.CarType;
import java.util.List;


public interface CarRepository extends JpaRepository<Car, Long> {
    List<Car> findByType(CarType type);
    long countByType(CarType type);
}