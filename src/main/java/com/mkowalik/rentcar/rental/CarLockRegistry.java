package com.mkowalik.rentcar.rental;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.locks.ReentrantLock;

import org.springframework.stereotype.Component;

/**
 * Hands out one in-memory lock per car, so the "is this car free?" check and the
 * save of a new reservation can run without another request booking the same car
 * in between. Bookings of different cars never block each other.
 *
 * <p>Locks live in this JVM only, so this protects a single app instance. With
 * several instances the lock has to move to the database (e.g. a
 * {@code PESSIMISTIC_WRITE} lock on the car row).
 *
 * <p>The map is never cleaned up; that is fine because the fleet is fixed.
 */
@Component
public class CarLockRegistry {

    private final ConcurrentMap<Long, ReentrantLock> locks = new ConcurrentHashMap<>();

    /**
     * Tries to take the lock for the given car without waiting.
     *
     * @return {@code true} if the caller now holds the lock and must later call
     *         {@link #unlock(Long)}; {@code false} if another thread holds it
     */
    public boolean tryLock(Long carId) {
        return lockFor(carId).tryLock();
    }

    /**
     * Releases the lock for the given car. Must be called by the thread that
     * took it, typically in a {@code finally} block.
     *
     * @throws IllegalMonitorStateException if the current thread does not hold the lock
     */
    public void unlock(Long carId) {
        ReentrantLock lock = locks.get(carId);
        if (lock == null) {
            throw new IllegalMonitorStateException("No lock was ever taken for car " + carId);
        }
        lock.unlock();
    }

    private ReentrantLock lockFor(Long carId) {
        return locks.computeIfAbsent(carId, id -> new ReentrantLock());
    }
}
