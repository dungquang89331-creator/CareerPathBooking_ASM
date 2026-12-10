package poly.edu.careerpath;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import poly.edu.careerpath.service.AccountPasswordService;

import static org.junit.jupiter.api.Assertions.*;

class AccountPasswordServiceTest {
    private final BCryptPasswordEncoder bcrypt = new BCryptPasswordEncoder(4);

    @Test
    void localDemoReadsAndWritesPlaintext() {
        AccountPasswordService service = new AccountPasswordService(bcrypt, true);
        String stored = service.encode("Demo@123");
        assertEquals("Demo@123", stored);
        assertTrue(service.matches("Demo@123", stored));
        assertTrue(service.matches("Demo@123", "Demo@123"));
        assertFalse(service.matches("Wrong@123", "Demo@123"));
    }

    @Test
    void localDemoCanReadOldBcryptHashes() {
        AccountPasswordService service = new AccountPasswordService(bcrypt, true);
        String hash = bcrypt.encode("Demo@123");
        assertTrue(service.matches("Demo@123", hash));
        assertFalse(service.matches("bad", hash));
    }

    @Test void productionAndNonLoopbackCannotEnablePlaintext() {
        var env = new org.springframework.mock.env.MockEnvironment();
        env.setActiveProfiles("local-demo", "prod");
        env.setProperty("server.address", "127.0.0.1");
        assertFalse(AccountPasswordService.demoAllowed(true, env));
        env.setActiveProfiles("local-demo");
        assertTrue(AccountPasswordService.demoAllowed(true, env));
        env.setProperty("server.address", "0.0.0.0");
        assertFalse(AccountPasswordService.demoAllowed(true, env));
        env.setActiveProfiles("prod");
        assertFalse(AccountPasswordService.demoAllowed(true, env));
    }

    @Test
    void productionRejectsPlaintextAndWritesBcrypt() {
        AccountPasswordService service = new AccountPasswordService(bcrypt, false);
        assertFalse(service.matches("Demo@123", "Demo@123"));
        String stored = service.encode("Demo@123");
        assertNotEquals("Demo@123", stored);
        assertTrue(service.matches("Demo@123", stored));
    }
}
