package poly.edu.careerpath.ui.utils;

import java.io.IOException;
import java.net.ProxySelector;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/** Wait for the actual local CareerPathBooking application before starting Chrome. */
public final class WebsiteReady {
    private static final HttpClient CLIENT = HttpClient.newBuilder()
            .proxy(ProxySelector.of(null))
            .connectTimeout(Duration.ofSeconds(2))
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();

    private WebsiteReady() {}

    public static HttpResponse<String> get(String url) throws IOException, InterruptedException {
        return CLIENT.send(HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(4)).GET().build(), HttpResponse.BodyHandlers.ofString());
    }

    public static void await(String base, int timeoutSeconds) {
        long deadline = System.nanoTime() + Duration.ofSeconds(timeoutSeconds).toNanos();
        String last = "No response";
        long nextLog = 0;
        System.out.println("[UI] Waiting for CareerPathBooking: " + base + "/home/index");
        do {
            try {
                HttpResponse<String> status = get(base + "/system/status");
                if (status.statusCode() == 200
                        && status.body().contains("CareerPath Booking Portal")
                        && status.body().matches("(?s).*\"status\"\\s*:\\s*\"UP\".*")) {
                    HttpResponse<String> home = get(base + "/home/index");
                    if (home.statusCode() == 200 && home.body().contains("cp-context")) {
                        System.out.println("[UI] Website ready. Starting Selenium Chrome.");
                        return;
                    }
                    last = "Homepage HTTP " + home.statusCode() + " or missing cp-context";
                } else {
                    last = "Status HTTP " + status.statusCode() + " or wrong application on this port";
                }
            } catch (IOException e) {
                last = e.getClass().getSimpleName() + (e.getMessage() == null ? "" : ": " + e.getMessage());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Website readiness check interrupted", e);
            }
            long now = System.nanoTime();
            if (now >= deadline) break;
            if (now >= nextLog) {
                System.out.println("[UI] Not ready: " + last + ". Waiting for Spring Boot...");
                nextLog = now + Duration.ofSeconds(10).toNanos();
            }
            try { Thread.sleep(Math.min(1000, Math.max(1, Duration.ofNanos(deadline - now).toMillis()))); }
            catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Website readiness check interrupted", e);
            }
        } while (System.nanoTime() < deadline);
        throw new IllegalStateException("Website not ready at " + base + "/home/index after "
                + timeoutSeconds + "s. Last check: " + last
                + ". Check the Spring Boot Run console and SQL Server. Start 01 - Website CareerPathBooking,"
                + " or use 00 - Web + Selenium Login. Chrome was not started.");
    }
}
