package poly.edu.careerpath.service;

import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class LoginRateLimiter {
    private static final int ATTEMPTS_PER_MINUTE = 20;
    private static final int MAX_CLIENTS = 4096;
    private final Clock clock;
    private final Map<String, Integer> attempts = new HashMap<>();
    private long window;

    @Autowired
    public LoginRateLimiter() {
        this(Clock.systemUTC());
    }

    LoginRateLimiter(Clock clock) {
        this.clock = clock;
    }

    public synchronized boolean allow(String address) {
        long minute = Instant.now(clock).getEpochSecond() / 60;
        if (minute != window) {
            attempts.clear();
            window = minute;
        }
        int used = attempts.getOrDefault(address, 0);
        if (used >= ATTEMPTS_PER_MINUTE || used == 0 && attempts.size() >= MAX_CLIENTS) {
            return false;
        }
        attempts.put(address, used + 1);
        return true;
    }
}
