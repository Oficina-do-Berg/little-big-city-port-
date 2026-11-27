package android.os;

public final class SystemClock {
    private static final long BOOT_NANO = System.nanoTime();

    private SystemClock() {
    }

    public static long elapsedRealtime() {
        return (System.nanoTime() - BOOT_NANO) / 1_000_000L;
    }
}
