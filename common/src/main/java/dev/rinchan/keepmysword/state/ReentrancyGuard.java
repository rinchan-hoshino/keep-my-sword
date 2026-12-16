package dev.rinchan.keepmysword.state;

/**
 * Lightweight per-thread reentrancy guard to break recursive call cycles with third-party mods
 * (e.g. Silent Gear's {@code MainPartItem.getMaxDamage -> PartManager.fromItem -> Ingredient.test}).
 */
public final class ReentrancyGuard {
    private final ThreadLocal<Boolean> active = ThreadLocal.withInitial(() -> Boolean.FALSE);

    /** Attempts to enter the guarded region. Returns {@code true} if entered, {@code false} if already active. */
    public boolean tryEnter() {
        if (Boolean.TRUE.equals(active.get())) {
            return false;
        }
        active.set(Boolean.TRUE);
        return true;
    }

    /** Exits the guarded region; always call in a {@code finally} block when {@link #tryEnter()} returned {@code true}. */
    public void exit() {
        active.set(Boolean.FALSE);
    }

    /** Returns whether the current thread is currently inside the guarded region. */
    public boolean isActive() {
        return Boolean.TRUE.equals(active.get());
    }
}
