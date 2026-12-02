package com.mkowalik.rentcar.rental;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import com.mkowalik.rentcar.dto.ReservationRequest;
import com.mkowalik.rentcar.dto.ReservationResponse;
import com.mkowalik.rentcar.model.CarType;
import com.mkowalik.rentcar.repository.ReservationRepository;
import com.mkowalik.rentcar.util.exceptions.NoCarAvailableException;
import static com.mkowalik.rentcar.rental.FixedClockTestConfig.NOW;

import static org.assertj.core.api.Assertions.assertThat;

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
    void parallelBookingsOfTheOnlyVanNeverDoubleBook() throws InterruptedException {
        // given: 1 VAN, 8 threads booking the same period at once
        // then: exactly 1 success, 7 NoCarAvailableException, 1 reservation saved
        int threads = 8;
        int rounds = 20;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            for (int round = 1; round < rounds; round++) {
                // a different, non-overlapping period each round
                LocalDateTime start = NOW.plusDays(1 + round * 10L);
                CountDownLatch ready = new CountDownLatch(threads); // every thread is waiting
                CountDownLatch go = new CountDownLatch(1);          // the start signal

                List<Future<ReservationResponse>> futures = new ArrayList<>();
                for (int i = 0; i < threads; i++) {
                    futures.add(pool.submit(() -> {
                        ready.countDown();
                        go.await();                                  // all threads start together
                        return rentalService.reserve(
                            new ReservationRequest(1L, CarType.VAN, start, 3));
                    }));
                }

                ready.await();   // wait until every thread is at the gate
                go.countDown();  // let them all go at once

                List<Long> carIds = new ArrayList<>();
                int failures = 0;
                for (Future<ReservationResponse> f : futures) {
                    try {
                        carIds.add(f.get(10, TimeUnit.SECONDS).carId());
                    } catch (ExecutionException | TimeoutException e) {
                        assertThat(e.getCause()).isInstanceOf(NoCarAvailableException.class);
                        failures++;
                    }
                }

                assertThat(carIds).hasSize(1).doesNotHaveDuplicates();
                assertThat(failures).isEqualTo(threads - 1);
                assertThat(reservationRepository.count()).isEqualTo(round * 1);
            }
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void parallelBookingsNeverExceedTheNumberOfCarsOfAType() throws InterruptedException {
        // given: 3 SEDANs, 10 threads booking the same period at once
        // then: exactly 3 successes, each on a different car
        int threads = 10;
        int rounds = 20;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            for (int round = 1; round < rounds; round++) {
                // a different, non-overlapping period each round
                LocalDateTime start = NOW.plusDays(1 + round * 10L);
                CountDownLatch ready = new CountDownLatch(threads); // every thread is waiting
                CountDownLatch go = new CountDownLatch(1);          // the start signal

                List<Future<ReservationResponse>> futures = new ArrayList<>();
                for (int i = 0; i < threads; i++) {
                    futures.add(pool.submit(() -> {
                        ready.countDown();
                        go.await();                                  // all threads start together
                        return rentalService.reserve(
                            new ReservationRequest(1L, CarType.SEDAN, start, 3));
                    }));
                }

                ready.await();   // wait until every thread is at the gate
                go.countDown();  // let them all go at once

                List<Long> carIds = new ArrayList<>();
                int failures = 0;
                for (Future<ReservationResponse> f : futures) {
                    try {
                        carIds.add(f.get(10, TimeUnit.SECONDS).carId());
                    } catch (ExecutionException | TimeoutException e) {
                        assertThat(e.getCause()).isInstanceOf(NoCarAvailableException.class);
                        failures++;
                    }
                }

                assertThat(carIds).hasSize(3).doesNotHaveDuplicates();
                assertThat(failures).isEqualTo(threads - 3);
                assertThat(reservationRepository.count()).isEqualTo(round * 3);
            }
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void parallelBookingsOfDifferentTypesDoNotBlockEachOther() throws InterruptedException {
        int threads = 30;
        int rounds = 20; // starting from 1
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            for (int round = 1; round < rounds; round++) {
                // a different, non-overlapping period each round
                LocalDateTime start = NOW.plusDays(1 + round * 10L);
                CountDownLatch ready = new CountDownLatch(threads); // every thread is waiting
                CountDownLatch go = new CountDownLatch(1);          // the start signal

                List<Future<ReservationResponse>> futures = new ArrayList<>();
                for (CarType type : CarType.values()){
                    for (int i = 0; i < threads/3; i++) {
                        futures.add(pool.submit(() -> {
                            ready.countDown();
                            go.await();                                  // all threads start together
                            return rentalService.reserve(
                                new ReservationRequest(1L, type, start, 3));
                        }));
                    }
                    }

                ready.await();   // wait until every thread is at the gate
                go.countDown();  // let them all go at once

                List<Long> carIds = new ArrayList<>();
                int failures = 0;
                for (Future<ReservationResponse> f : futures) {
                    try {
                        carIds.add(f.get(10, TimeUnit.SECONDS).carId());
                    } catch (ExecutionException | TimeoutException e) {
                        assertThat(e.getCause()).isInstanceOf(NoCarAvailableException.class);
                        failures++;
                    }
                }

                assertThat(carIds).hasSize(6).doesNotHaveDuplicates();
                assertThat(failures).isEqualTo(threads - 6);
                assertThat(reservationRepository.count()).isEqualTo(round * 6); 
            }
        } finally {
            pool.shutdownNow();
        }
    }
}
