package poly.edu.careerpath.service;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LoginRateLimiterTest {
    @Test
    void limitsOneClientAndResetsInTheNextMinute() {
        Clock clock = mock(Clock.class);
        Instant first = Instant.parse("2026-12-07T00:00:02Z");
        when(clock.instant()).thenReturn(first);
        when(clock.getZone()).thenReturn(ZoneOffset.UTC);
        var limiter = new LoginRateLimiter(clock);
        for (int i = 0; i < 20; i++) assertTrue(limiter.allow("192.0.2.1"));
        assertFalse(limiter.allow("192.0.2.1"));
        assertTrue(limiter.allow("192.0.2.2"));
        when(clock.instant()).thenReturn(first.plusSeconds(60));
        assertTrue(limiter.allow("192.0.2.1"));
    }
}
