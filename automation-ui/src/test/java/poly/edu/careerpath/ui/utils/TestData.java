package poly.edu.careerpath.ui.utils;

import java.util.Locale;
import java.util.UUID;

/** Synthetic demo accounts seeded by CareerPathBooking_ASM_TEST.sql. */
public final class TestData {
    private TestData() {}
    public static String username(String role) {
        return System.getenv().getOrDefault("UI_" + role.toUpperCase(Locale.ROOT) + "_USER", role);
    }
    public static String password(String role) {
        return System.getenv().getOrDefault("UI_" + role.toUpperCase(Locale.ROOT) + "_PASSWORD", "123456");
    }
    public static String uniqueId() {
        return "qa_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    }
}
