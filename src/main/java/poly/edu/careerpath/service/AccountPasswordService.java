package poly.edu.careerpath.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import poly.edu.careerpath.exception.BusinessException;
import java.util.Arrays;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * Password storage strategy for the LOCAL-DEMO version.
 * Plaintext reads/writes are confined to the local-demo profile; existing BCrypt hashes remain readable.
 * When demo mode is disabled, only BCrypt hashes authenticate.
 */
@Service
public class AccountPasswordService {
    private final BCryptPasswordEncoder bcrypt;
    private final boolean plaintextDemoEnabled;

    @Autowired
    public AccountPasswordService(BCryptPasswordEncoder bcrypt,
            @Value("${app.auth.demo-plaintext-enabled:false}") boolean requested,
            Environment environment) {
        this(bcrypt, demoAllowed(requested, environment));
    }

    public static boolean demoAllowed(boolean requested, Environment environment) {
        var profiles = Arrays.asList(environment.getActiveProfiles());
        String address = environment.getProperty("server.address", "");
        return requested && profiles.contains("local-demo") && !profiles.contains("prod")
                && (address.equals("127.0.0.1") || address.equals("::1"));
    }

    public AccountPasswordService(BCryptPasswordEncoder bcrypt, boolean plaintextDemoEnabled) {
        this.bcrypt = bcrypt;
        this.plaintextDemoEnabled = plaintextDemoEnabled;
    }

    public String encode(String rawPassword) {
        if (rawPassword == null) throw new IllegalArgumentException("Password cannot be null");
        if (plaintextDemoEnabled) {
            if (rawPassword.startsWith("$2")) throw new BusinessException("Mật khẩu demo không được bắt đầu bằng $2.");
            return rawPassword;
        }
        return bcrypt.encode(rawPassword);
    }

    public boolean matches(String rawPassword, String storedPassword) {
        if (rawPassword == null || storedPassword == null) return false;
        if (isBcrypt(storedPassword)) {
            try { return bcrypt.matches(rawPassword, storedPassword); } catch (IllegalArgumentException invalid) { return false; }
        }
        if (!plaintextDemoEnabled || storedPassword.startsWith("$2")) return false;
        byte[] entered = rawPassword.getBytes(StandardCharsets.UTF_8);
        byte[] stored = storedPassword.getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(entered, stored);
    }

    private boolean isBcrypt(String stored) {
        return stored.matches("\\$2[aby]\\$\\d{2}\\$[./A-Za-z0-9]{53}");
    }
}
