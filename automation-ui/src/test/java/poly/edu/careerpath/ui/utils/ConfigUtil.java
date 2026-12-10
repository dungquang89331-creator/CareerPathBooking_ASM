package poly.edu.careerpath.ui.utils;

import java.net.URI;
import java.util.Set;

/** Local settings: no VM options are needed when running in IntelliJ. */
public final class ConfigUtil {
    private ConfigUtil() {}

    public static String baseUrl() {
        String url = System.getProperty("ui.baseUrl", "http://127.0.0.1:8081").replaceAll("/+$", "");
        URI uri = URI.create(url);
        if (!"http".equals(uri.getScheme()) || uri.getHost() == null
                || !Set.of("localhost", "127.0.0.1").contains(uri.getHost())
                || !uri.getPath().isEmpty() || uri.getUserInfo() != null
                || uri.getQuery() != null || uri.getFragment() != null) {
            throw new IllegalArgumentException("Only local CareerPathBooking URLs are supported (e.g. http://127.0.0.1:8081)");
        }
        return url;
    }

    public static int startupTimeoutSeconds() {
        return Math.max(1, Math.min(300, Integer.getInteger("ui.startupTimeoutSeconds", 90)));
    }

    public static boolean headless() {
        return Boolean.parseBoolean(System.getProperty("ui.headless", "false"));
    }

    public static boolean allowWrites() {
        return Boolean.parseBoolean(System.getProperty("ui.allowWrites", "true"));
    }

    public static void demoPause() { pause("ui.demoDelayMs", 450); }
    public static void beforeClose() { pause("ui.closeDelayMs", 1500); }
    private static void pause(String property, int defaultMs) {
        if (headless()) return;
        int ms = Math.max(0, Math.min(5000, Integer.getInteger(property, defaultMs)));
        try { Thread.sleep(ms); }
        catch (InterruptedException e) { Thread.currentThread().interrupt(); throw new IllegalStateException("Test interrupted", e); }
    }
}
