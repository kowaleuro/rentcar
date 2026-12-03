package com.mkowalik.rentcar.rental;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

class CarLockRegistryTest {

    private final CarLockRegistry carLockRegistry = new CarLockRegistry();

    @Test
    void tryLockSucceedsOnAFreeCar() {
       carLockRegistry.tryLock(1L);
        assertThat(carLockRegistry.tryLock(1L))
            .isEqualTo(true);
        assertThat(carLockRegistry.tryLock(1L))
            .isEqualTo(true);
        // Rentrant lock should allow same thread without an error
        
            
    }

    @Test
    void tryLockFailsWhileAnotherThreadHoldsTheSameCar() throws InterruptedException {
        // given: another thread holds the lock for car 1
        // then: tryLock(1L) on this thread returns false
        int threads = 2;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            CountDownLatch ready = new CountDownLatch(threads); // every thread is waiting
            CountDownLatch go = new CountDownLatch(1);
            List<Future<Boolean>> futures = new ArrayList<>();          // the start signal
            for (int i = 0; i < threads; i++) {
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    go.await();                                  // all threads start together
                    return carLockRegistry.tryLock(1L);
                }));
            }

            ready.await();   // wait until every thread is at the gate
            go.countDown();  // let them all go at once

            int failures = 0;
            for (Future<Boolean> f : futures) {
                try {
                    if (f.get(10, TimeUnit.SECONDS) == false){
                        failures ++;
                    }
                } catch (ExecutionException | TimeoutException e) {}
            }

            assertThat(failures).isEqualTo(1);
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void differentCarsDoNotBlockEachOther() throws InterruptedException {
        // given: another thread holds the lock for car 1
        // then: tryLock(2L) on this thread returns true
        int threads = 12;
        long[] cars = {1L, 2L, 3L};
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            CountDownLatch ready = new CountDownLatch(threads); // every thread is waiting
            CountDownLatch go = new CountDownLatch(1);
            List<Future<Boolean>> futures = new ArrayList<>();          // the start signal
            for (Long carId : cars) {
                for (int i = 0; i < threads/cars.length; i++) {
                    futures.add(pool.submit(() -> {
                        ready.countDown();
                        go.await();                                  // all threads start together
                        return carLockRegistry.tryLock(carId);
                    }));
                }
            }

            ready.await();   // wait until every thread is at the gate
            go.countDown();  // let them all go at once

            int failures = 0;
            for (Future<Boolean> f : futures) {
                try {
                    if (f.get(10, TimeUnit.SECONDS) == false){
                        failures ++;
                    }
                } catch (ExecutionException | TimeoutException e) {}
            }

            assertThat(failures).isEqualTo(threads - cars.length);
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void carCanBeLockedAgainAfterUnlock() throws InterruptedException {
        Thread threadA = new Thread(() -> {
            carLockRegistry.tryLock(1L);
            carLockRegistry.unlock(1L);
        });
        threadA.start();
        threadA.join();          // wait until thread A has finished

        // then: thread B (the test thread) can lock car 1
        assertThat(carLockRegistry.tryLock(1L)).isTrue();
    }

    @Test
    void unlockWithoutHoldingTheLockThrows() {
        // then: unlock(1L) without a prior tryLock throws IllegalMonitorStateException
        assertThatThrownBy(() -> carLockRegistry.unlock(1L))
            .isInstanceOf(IllegalMonitorStateException.class)
            .hasMessage("No lock was ever taken for car 1");
    }
}
