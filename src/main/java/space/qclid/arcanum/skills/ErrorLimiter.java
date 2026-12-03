package space.qclid.arcanum.skills;

import java.util.HashMap;
import java.util.Map;
import java.util.function.LongSupplier;

/** Lets an error be logged at most once per key per time window, so a broken perk cannot flood the console. */
public final class ErrorLimiter {

    private final long windowMillis;
    private final LongSupplier clock;
    private final Map<String, Long> lastLogged = new HashMap<>();

    public ErrorLimiter(long windowMillis, LongSupplier clock) {
        this.windowMillis = windowMillis;
        this.clock = clock;
    }

    public synchronized boolean shouldLog(String key) {
        long now = clock.getAsLong();
        Long last = lastLogged.get(key);
        if (last != null && now - last < windowMillis) return false;
        lastLogged.put(key, now);
        return true;
    }
}
