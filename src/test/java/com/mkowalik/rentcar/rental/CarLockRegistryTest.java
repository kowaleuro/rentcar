package com.mkowalik.rentcar.rental;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

/**
 * Plain unit test, no Spring: just {@code new CarLockRegistry()}.
 * Threads are needed where a lock must be held by "someone else".
 */
class CarLockRegistryTest {

    @Test
    @Disabled("TODO")
    void tryLockSucceedsOnAFreeCar() {
        // then: tryLock(1L) returns true
    }

    @Test
    @Disabled("TODO")
    void tryLockFailsWhileAnotherThreadHoldsTheSameCar() {
        // given: another thread holds the lock for car 1
        // then: tryLock(1L) on this thread returns false
    }

    @Test
    @Disabled("TODO")
    void differentCarsDoNotBlockEachOther() {
        // given: another thread holds the lock for car 1
        // then: tryLock(2L) on this thread returns true
    }

    @Test
    @Disabled("TODO")
    void carCanBeLockedAgainAfterUnlock() {
        // given: thread A locks and unlocks car 1
        // then: thread B can lock car 1
    }

    @Test
    @Disabled("TODO")
    void unlockWithoutHoldingTheLockThrows() {
        // then: unlock(1L) without a prior tryLock throws IllegalMonitorStateException
    }
}
