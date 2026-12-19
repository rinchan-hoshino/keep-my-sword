package dev.rinchan.keepmysword.state;

/**
 * Per-thread durability lifecycle context shared between {@code ItemStackMixin} (default priority)
 * and {@code ItemStackBreakFallbackMixin} (priority 2000, last-resort destruction safety net).
 */
public final class HurtBreakContext {
    private static final ThreadLocal<Integer> CONVERT_ON_BREAK_DEPTH = ThreadLocal.withInitial(() -> 0);
    private static final ThreadLocal<Integer> HURT_AND_BREAK_DEPTH = ThreadLocal.withInitial(() -> 0);
    private static final ThreadLocal<Integer> BEFORE_DAMAGE = new ThreadLocal<>();

    private HurtBreakContext() {}

    public static void enterConvertOnBreak() {
        CONVERT_ON_BREAK_DEPTH.set(CONVERT_ON_BREAK_DEPTH.get() + 1);
    }

    public static void exitConvertOnBreak() {
        int next = CONVERT_ON_BREAK_DEPTH.get() - 1;
        CONVERT_ON_BREAK_DEPTH.set(Math.max(0, next));
    }

    public static boolean isInConvertOnBreak() {
        return CONVERT_ON_BREAK_DEPTH.get() > 0;
    }

    public static void enterHurtAndBreak() {
        HURT_AND_BREAK_DEPTH.set(HURT_AND_BREAK_DEPTH.get() + 1);
    }

    public static void exitHurtAndBreak() {
        int next = HURT_AND_BREAK_DEPTH.get() - 1;
        HURT_AND_BREAK_DEPTH.set(Math.max(0, next));
    }

    public static boolean isInHurtAndBreak() {
        return HURT_AND_BREAK_DEPTH.get() > 0;
    }

    public static void setBeforeDamage(int damage) {
        BEFORE_DAMAGE.set(damage);
    }

    public static Integer getBeforeDamage() {
        return BEFORE_DAMAGE.get();
    }

    public static void clearBeforeDamage() {
        BEFORE_DAMAGE.remove();
    }
}
