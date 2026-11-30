package com.mkowalik.rentcar.rental;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import com.mkowalik.rentcar.repository.ReservationRepository;

/**
 * TODO step 5: parallel reserve() calls never double-book.
 *
 * Not @Transactional on purpose: each worker thread must commit for real,
 * otherwise the test can't see the race the locks protect against.
 *
 * Shape of each test: an ExecutorService with N threads, a CountDownLatch so
 * they all call reserve() at the same moment, then count the successes.
 * Repeat for many rounds (each round with a different period) to make a
 * race likely to show up.
 */
@SpringBootTest
@Import(FixedClockTestConfig.class)
class RentalServiceConcurrencyTest {

    @Autowired
    RentalService rentalService;

    @Autowired
    ReservationRepository reservationRepository;

    @BeforeEach
    void clearReservations() {
        reservationRepository.deleteAll();
    }

    @Test
    @Disabled("TODO")
    void parallelBookingsOfTheOnlyVanNeverDoubleBook() {
        // given: 1 VAN, 8 threads booking the same period at once
        // then: exactly 1 success, 7 NoCarAvailableException, 1 reservation saved
    }

    @Test
    @Disabled("TODO")
    void parallelBookingsNeverExceedTheNumberOfCarsOfAType() {
        // given: 3 SEDANs, 10 threads booking the same period at once
        // then: exactly 3 successes, each on a different car
    }

    @Test
    @Disabled("TODO")
    void parallelBookingsOfDifferentTypesDoNotBlockEachOther() {
        // given: threads booking SEDAN, SUV and VAN at once
        // then: every type gets its full capacity booked
    }
}
