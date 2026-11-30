package com.mkowalik.rentcar.rental;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import com.mkowalik.rentcar.dto.ReservationRequest;
import com.mkowalik.rentcar.model.CarType;
import com.mkowalik.rentcar.repository.ReservationRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.mkowalik.rentcar.dto.ReservationResponse;
import com.mkowalik.rentcar.util.exceptions.NoCarAvailableException;
import com.mkowalik.rentcar.util.exceptions.ObjectNotFoundException;

import static com.mkowalik.rentcar.rental.FixedClockTestConfig.NOW;

/**
 * TODO step 4: service tests required by the PDF.
 *
 * Fleet from application.properties: SEDAN=3, SUV=2, VAN=1.
 * Seeded customers: ids 1 and 2.
 * "Now" is fixed at {@link FixedClockTestConfig#NOW}.
 */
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
    @Disabled("TODO")
    void assignsDifferentCarsToOverlappingBookingsOfSameType() {
        // given: two overlapping SEDAN bookings
        // then: both succeed and got different car ids
    }

    // --- Overlap rules: a rental occupies [start, start + days) ---

    @Test
    @Disabled("TODO")
    void rejectsOverlappingBookingWhenTypeIsFull() {
        // given: the only VAN is booked NOW+1d for 3 days
        // when: booking VAN starting NOW+2d (inside that period)
        // then: NoCarAvailableException
    }

    @Test
    @Disabled("TODO")
    void allowsBackToBackBookingWhereEndEqualsStart() {
        // given: the only VAN is booked NOW+1d for 3 days (ends NOW+4d)
        // when: booking VAN starting exactly NOW+4d
        // then: succeeds
    }

    @Test
    @Disabled("TODO")
    void allowsSameCarInANonOverlappingPeriod() {
        // given: the only VAN is booked in week 1
        // when: booking VAN in week 3
        // then: succeeds
    }

    // --- Start time validation (fixed clock) ---

    @Test
    @Disabled("TODO")
    void rejectsReservationStartingInThePast() {
        // when: start = NOW.minusMinutes(1)
        // then: IllegalArgumentException
    }

    @Test
    @Disabled("TODO")
    void acceptsReservationStartingExactlyNow() {
        // when: start = NOW
        // then: succeeds
    }

    // --- Customer ---

    @Test
    @Disabled("TODO")
    void rejectsUnknownCustomer() {
        // when: customerId = 999
        // then: ObjectNotFoundException
    }

    // --- Availability query ---

    @Test
    @Disabled("TODO")
    void findAvailableCarByTypeExcludesBookedCars() {
        // given: one SUV booked for a period
        // when: asking for available SUVs in that period
        // then: exactly 1 car returned
    }
}
