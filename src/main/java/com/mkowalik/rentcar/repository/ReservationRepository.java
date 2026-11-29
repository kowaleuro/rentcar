package com.mkowalik.rentcar.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.mkowalik.rentcar.model.Car;
import com.mkowalik.rentcar.model.Customer;
import com.mkowalik.rentcar.model.Reservation;

import java.time.LocalDateTime;
import java.util.List;


public interface ReservationRepository extends JpaRepository<Reservation, Long>{
    List<Reservation> findByCar(Car car);
    List<Reservation> findByCustomer(Customer customer);
    boolean existsByCarAndEndTimeAfterAndStarTimeBefore(Car car, LocalDateTime from, LocalDateTime after);
}
