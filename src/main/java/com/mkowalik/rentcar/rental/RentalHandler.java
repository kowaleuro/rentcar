package com.mkowalik.rentcar.rental;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mkowalik.rentcar.model.Car;
import com.mkowalik.rentcar.model.Customer;
import com.mkowalik.rentcar.model.Reservation;
import com.mkowalik.rentcar.repository.ReservationRepository;

@Service
public class RentalHandler {
    private final ReservationRepository reservationRepository;

    public RentalHandler(ReservationRepository reservationRepository){
        this.reservationRepository = reservationRepository;
    }

    @Transactional
    public Optional<Reservation> writeIfAvailable(Customer customer, Car car, LocalDateTime start, int days){
        if (!isCarReserved(car, start, days)){
            Reservation reservation = new Reservation(
                customer,
                car,
                start,
                days
            );
            reservationRepository.save(reservation);
            return Optional.of(reservation);
        }
        return Optional.empty();
    }

    public  boolean isCarReserved(Car car, LocalDateTime start, int days){
        return reservationRepository.existsByCarAndEndTimeAfterAndStartTimeBefore(
                car,
                start,
                start.plusDays(days)
            );
    }
}
