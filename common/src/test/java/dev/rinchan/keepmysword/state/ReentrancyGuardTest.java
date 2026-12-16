package dev.rinchan.keepmysword.state;

import static org.junit.jupiter.api.Assertions.*;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class ReentrancyGuardTest {
    @Test
    void breaksRecursiveCycleAndRestoresOnExit() {
        ReentrancyGuard guard = new ReentrancyGuard();
        AtomicInteger depth = new AtomicInteger();

        Runnable recursive = new Runnable() {
            @Override
            public void run() {
                if (!guard.tryEnter()) {
                    return;
                }
                try {
                    depth.incrementAndGet();
                    this.run(); // Simulates Ingredient.test -> isBroken -> getMaxDamage -> Ingredient.test
                } finally {
                    guard.exit();
                }
            }
        };

        recursive.run();
        assertEquals(1, depth.get(), "Reentrant call must be skipped to prevent StackOverflowError");
        assertFalse(guard.isActive(), "Guard must be released after outer call exits");

        // Subsequent non-reentrant call must enter normally
        recursive.run();
        assertEquals(2, depth.get());
    }

    @Test
    void restoresStateAfterException() {
        ReentrancyGuard guard = new ReentrancyGuard();
        assertThrows(IllegalStateException.class, () -> {
            assertTrue(guard.tryEnter());
            try {
                throw new IllegalStateException("boom");
            } finally {
                guard.exit();
            }
        });
        assertFalse(guard.isActive());
        assertTrue(guard.tryEnter());
        guard.exit();
    }

    @Test
    void isolatesStatePerThread() throws InterruptedException {
        ReentrancyGuard guard = new ReentrancyGuard();
        CountDownLatch entered = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        AtomicBoolean otherEntered = new AtomicBoolean(false);

        Thread t = new Thread(() -> {
            if (guard.tryEnter()) {
                try {
                    otherEntered.set(true);
                    entered.countDown();
                    release.await();
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                } finally {
                    guard.exit();
                }
            }
        });
        t.start();
        entered.await();

        assertTrue(guard.tryEnter(), "Main thread must not be blocked by another thread's active guard");
        guard.exit();

        release.countDown();
        t.join(2000);
        assertTrue(otherEntered.get());
    }
}
