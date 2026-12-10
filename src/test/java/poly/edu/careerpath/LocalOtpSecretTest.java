package poly.edu.careerpath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import poly.edu.careerpath.util.LocalOtpSecret;
import java.nio.file.*;
import java.util.Base64;
import static org.junit.jupiter.api.Assertions.*;
class LocalOtpSecretTest {
    @TempDir Path dir;
    @Test void createsStableDistinctKeys() throws Exception {
        Path a=dir.resolve("one/otp.key"), b=dir.resolve("two/otp.key");
        String key=LocalOtpSecret.loadOrCreate(a);
        assertEquals(32,Base64.getDecoder().decode(key).length);
        assertEquals(key,LocalOtpSecret.loadOrCreate(a));
        assertNotEquals(key,LocalOtpSecret.loadOrCreate(b));
    }
    @Test void invalidExistingKeyIsNotOverwritten() throws Exception {
        Path a=dir.resolve("otp.key"); Files.writeString(a,"invalid");
        assertThrows(java.io.IOException.class,()->LocalOtpSecret.loadOrCreate(a));
        assertEquals("invalid",Files.readString(a));
    }
}
