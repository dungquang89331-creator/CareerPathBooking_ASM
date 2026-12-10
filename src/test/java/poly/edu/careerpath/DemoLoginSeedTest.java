package poly.edu.careerpath;

import org.junit.jupiter.api.Test;
import poly.edu.careerpath.config.BeanConfig;
import poly.edu.careerpath.service.AccountPasswordService;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

class DemoLoginSeedTest {
    @Test void allSqlSeedPasswordsMatchLocalDemo() throws Exception {
        var encoder = new BeanConfig().passwordEncoder();
        var passwords = new AccountPasswordService(encoder, true);
        String full = Files.readString(Path.of("CareerPathBooking_MERGED.sql"));
        for (String username : new String[]{"admin", "student", "consultant"}) {
            assertTrue(full.contains("VALUES(N'" + username + "',N'123456'"), username);
            assertTrue(passwords.matches("123456", "123456"), username);
            assertFalse(passwords.matches("wrong", "123456"), username);
        }
        assertTrue(full.contains("DECLARE @ResetDemoAccounts BIT = 0;"));
        assertFalse(new AccountPasswordService(encoder, false).matches("123456", "123456"));
    }
    @Test void malformedBcryptNeverFallsBackToPlaintext() {
        var passwords = new AccountPasswordService(new BeanConfig().passwordEncoder(), true);
        assertFalse(passwords.matches("$2b$12$truncated", "$2b$12$truncated"));
    }
}
