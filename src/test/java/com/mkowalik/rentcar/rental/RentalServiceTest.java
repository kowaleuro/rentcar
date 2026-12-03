package com.mkowalik.rentcar.rental;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import com.mkowalik.rentcar.dto.AvailableCarsRequest;
import com.mkowalik.rentcar.dto.ReservationRequest;
import com.mkowalik.rentcar.model.CarType;
import com.mkowalik.rentcar.repository.ReservationRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDateTime;

import com.mkowalik.rentcar.dto.ReservationResponse;
import com.mkowalik.rentcar.util.exceptions.IllegalTimeException;
import com.mkowalik.rentcar.util.exceptions.NoCarAvailableException;
import com.mkowalik.rentcar.util.exceptions.ObjectNotFoundException;

import static com.mkowalik.rentcar.rental.FixedClockTestConfig.NOW;

@SpringBootTest
@Import(FixedClockTestConfig.class)
class RentalServiceTest {

    @Autowired
    RentalService rentalService;

    @Autowired
    ReservationRepository reservationRepository;

    @BeforeEach
    void clearReservations() {
        // The H2 database lives for the whole test run, so start every test empty
        reservationRepository.deleteAll();
    }

    // --- Limited number of cars per type ---

    @Test
    void booksEveryCarOfATypeThenThrowsNoCarAvailable() {
        ReservationRequest request = new ReservationRequest(1L, CarType.SUV, NOW.plusDays(1), 3);
    
        // rental.fleet.capacity.suv=2 hence max of 2 SUV cars at a time
        ReservationResponse first  = rentalService.reserve(request);
        ReservationResponse second = rentalService.reserve(request);

        assertThat(first.carId()).
            isNotEqualTo(second.carId());
        
        assertThatThrownBy(() -> rentalService.reserve(request))
            .isInstanceOf(NoCarAvailableException.class)
            .hasMessage("No car is available");
        
        assertThat(reservationRepository.count())
            .isEqualTo(2);
    }

    @Test
    void assignsDifferentCarsToOverlappingBookingsOfSameType() {
        ReservationRequest request = new ReservationRequest(1L, CarType.SEDAN, NOW.plusDays(1), 3);
    
        ReservationResponse first  = rentalService.reserve(request);
        ReservationResponse second = rentalService.reserve(request);

        assertThat(first.carId()).
            isNotEqualTo(second.carId());
        
        assertThat(reservationRepository.count())
            .isEqualTo(2);
    }

    // --- Overlap rules: a rental occupies [start, start + days) ---

    @Test
    void rejectsOverlappingBookingWhenTypeIsFull() {
        ReservationRequest requestFirst = new ReservationRequest(1L, CarType.VAN, NOW.plusDays(1), 3);
        ReservationRequest requestSecond = new ReservationRequest(1L, CarType.VAN, NOW.plusDays(3), 3);

        // overlap and there is only one van (rental.fleet.capacity.van=1)
        rentalService.reserve(requestFirst);
        
        assertThatThrownBy(() -> rentalService.reserve(requestSecond))
            .isInstanceOf(NoCarAvailableException.class)
            .hasMessage("No car is available");
        
        assertThat(reservationRepository.count())
            .isEqualTo(1);
    }

    @Test
    void allowsBackToBackBookingWhereEndEqualsStart() {
        ReservationRequest requestFirst = new ReservationRequest(1L, CarType.VAN, NOW.plusDays(1), 3);
        ReservationRequest requestSecond = new ReservationRequest(1L, CarType.VAN, NOW.plusDays(4), 3);

        // overlap and there is only one van (rental.fleet.capacity.van=1)
            ReservationResponse first  = rentalService.reserve(requestFirst);
        ReservationResponse second = rentalService.reserve(requestSecond);
        
        // If number of VANs modified remove!
        assertThat(first.carId()).
            isEqualTo(second.carId());
        
        assertThat(reservationRepository.count())
            .isEqualTo(2);
    }

    @Test
    void allowsSameCarInANonOverlappingPeriod() {
        ReservationRequest requestFirst = new ReservationRequest(1L, CarType.VAN, NOW.plusDays(1), 10);
        ReservationRequest requestSecond = new ReservationRequest(1L, CarType.VAN, NOW.plusDays(15), 3);

        // overlap and there is only one van (rental.fleet.capacity.van=1)
        ReservationResponse first  = rentalService.reserve(requestFirst);
        ReservationResponse second = rentalService.reserve(requestSecond);
        
        // If number of VANs modified remove!
        assertThat(first.carId()).
            isEqualTo(second.carId());
        
        assertThat(reservationRepository.count())
            .isEqualTo(2);
    }

    // --- Start time validation (fixed clock) ---

    @Test
    void rejectsReservationStartingInThePast() {
        LocalDateTime sDateTime = NOW.minusDays(1);
        ReservationRequest request = new ReservationRequest(1L, CarType.SEDAN, sDateTime, 3);
        
        assertThatThrownBy(() -> rentalService.reserve(request))
            .isInstanceOf(IllegalTimeException.class)
            .hasMessage("Reservation cannot start in the past");
    }

    @Test
    void acceptsReservationStartingExactlyNow() {
        ReservationRequest request = new ReservationRequest(1L, CarType.SEDAN, NOW, 3);
    
        rentalService.reserve(request);

        assertThat(reservationRepository.count())
            .isEqualTo(1);
        
    }

    // --- Customer ---

    @Test
    void rejectsUnknownCustomer() {
        ReservationRequest request = new ReservationRequest(99L, CarType.SEDAN, NOW, 3);
    
        assertThatThrownBy(() -> rentalService.reserve(request))
            .isInstanceOf(ObjectNotFoundException.class)
            .hasMessage("Object of class: Customer, with id: 99 couldn't be found");
        
    }

    // --- Availability query ---

    @Test
    void findAvailableCarByTypeExcludesBookedCars() {
        // given: one SUV booked for a period
        // when: asking for available SUVs in that period
        // then: exactly 1 car returned
        ReservationRequest requestReservationRequest = new ReservationRequest(1L, CarType.SUV, NOW.plusDays(1), 10);

        rentalService.reserve(requestReservationRequest);

        AvailableCarsRequest requestAvailableCarsRequest = new AvailableCarsRequest(CarType.SUV, NOW.plusDays(2), 5);
        

        assertThat(rentalService.findAvailableCarByType(requestAvailableCarsRequest).cars().size())
            .isEqualTo(1);
            
    }

    @Test
    void findAvailableCarByTypeAllCarsAreBooked() {
        // given: one VAN booked for a period
        // when: asking for available SUVs in that period
        // then: empty list returned
        ReservationRequest requestReservationRequest = new ReservationRequest(1L, CarType.VAN, NOW.plusDays(1), 10);

        rentalService.reserve(requestReservationRequest);

        AvailableCarsRequest requestAvailableCarsRequest = new AvailableCarsRequest(CarType.VAN, NOW.plusDays(2), 5);
        

        assertThat(rentalService.findAvailableCarByType(requestAvailableCarsRequest).cars().size())
            .isEqualTo(0);
    }
}
