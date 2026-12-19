package dev.rinchan.keepmysword.state;

import static org.junit.jupiter.api.Assertions.*;

import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;

class HurtBreakContextTest {
    @Test
    void convertOnBreakSupportsNestedCallsAndClampsAtZero() {
        assertFalse(HurtBreakContext.isInConvertOnBreak());
        HurtBreakContext.enterConvertOnBreak();
        assertTrue(HurtBreakContext.isInConvertOnBreak());
        HurtBreakContext.enterConvertOnBreak();
        assertTrue(HurtBreakContext.isInConvertOnBreak());

        HurtBreakContext.exitConvertOnBreak();
        assertTrue(HurtBreakContext.isInConvertOnBreak());
        HurtBreakContext.exitConvertOnBreak();
        assertFalse(HurtBreakContext.isInConvertOnBreak());

        // Extra exit must never underflow into negative depth
        HurtBreakContext.exitConvertOnBreak();
        assertFalse(HurtBreakContext.isInConvertOnBreak());
        HurtBreakContext.enterConvertOnBreak();
        assertTrue(HurtBreakContext.isInConvertOnBreak());
        HurtBreakContext.exitConvertOnBreak();
        assertFalse(HurtBreakContext.isInConvertOnBreak());
    }

    @Test
    void hurtAndBreakSupportsNestedCallsAndClampsAtZero() {
        assertFalse(HurtBreakContext.isInHurtAndBreak());
        HurtBreakContext.enterHurtAndBreak();
        HurtBreakContext.enterHurtAndBreak();
        assertTrue(HurtBreakContext.isInHurtAndBreak());

        HurtBreakContext.exitHurtAndBreak();
        assertTrue(HurtBreakContext.isInHurtAndBreak());
        HurtBreakContext.exitHurtAndBreak();
        assertFalse(HurtBreakContext.isInHurtAndBreak());

        HurtBreakContext.exitHurtAndBreak();
        assertFalse(HurtBreakContext.isInHurtAndBreak());
    }

    @Test
    void beforeDamageLifecycleStoresAndClearsValue() {
        assertNull(HurtBreakContext.getBeforeDamage());
        HurtBreakContext.setBeforeDamage(42);
        assertEquals(42, HurtBreakContext.getBeforeDamage());
        HurtBreakContext.clearBeforeDamage();
        assertNull(HurtBreakContext.getBeforeDamage());
    }

    @Test
    void stateIsIsolatedPerThread() throws InterruptedException {
        HurtBreakContext.enterConvertOnBreak();
        HurtBreakContext.enterHurtAndBreak();
        HurtBreakContext.setBeforeDamage(99);
        try {
            AtomicBoolean otherSawConvert = new AtomicBoolean(true);
            AtomicBoolean otherSawHurt = new AtomicBoolean(true);
            AtomicBoolean otherSawBeforeDamage = new AtomicBoolean(true);

            Thread worker = new Thread(() -> {
                otherSawConvert.set(HurtBreakContext.isInConvertOnBreak());
                otherSawHurt.set(HurtBreakContext.isInHurtAndBreak());
                otherSawBeforeDamage.set(HurtBreakContext.getBeforeDamage() != null);
            });
            worker.start();
            worker.join();

            assertFalse(otherSawConvert.get());
            assertFalse(otherSawHurt.get());
            assertFalse(otherSawBeforeDamage.get());
        } finally {
            HurtBreakContext.exitConvertOnBreak();
            HurtBreakContext.exitHurtAndBreak();
            HurtBreakContext.clearBeforeDamage();
        }
    }
}
