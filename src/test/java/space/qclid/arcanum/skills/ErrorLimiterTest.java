package space.qclid.arcanum.skills;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ErrorLimiterTest {

    @Test
    void logsOncePerKeyPerWindow() {
        long[] now = {0};
        ErrorLimiter limiter = new ErrorLimiter(60_000, () -> now[0]);
        assertTrue(limiter.shouldLog("logging"));
        assertFalse(limiter.shouldLog("logging"));
        assertTrue(limiter.shouldLog("farming"));
        now[0] = 59_999;
        assertFalse(limiter.shouldLog("logging"));
        now[0] = 60_000;
        assertTrue(limiter.shouldLog("logging"));
    }
}
