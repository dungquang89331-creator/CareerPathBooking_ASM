package poly.edu.careerpath.service;

import java.net.SocketTimeoutException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class GeminiServiceTest {
    private static final String ENDPOINT =
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.1-flash-lite:generateContent";

    private MockRestServiceServer server;
    private GeminiService service;

    @BeforeEach
    void setUp() {
        RestTemplate http = new RestTemplate();
        server = MockRestServiceServer.bindTo(http).build();
        service = new GeminiService("test-key", "gemini-3.1-flash-lite", 1, 2, http);
    }

    @Test
    void authenticatesWithHeaderAndKeepsVietnamese() {
        server.expect(requestTo(ENDPOINT))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("x-goog-api-key", "test-key"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andRespond(withSuccess("""
                    {"candidates":[{"finishReason":"STOP","content":{"parts":[
                        {"thought":true,"text":"internal"},{"text":"Kỹ sư phần mềm"}]}}]}
                    """, MediaType.APPLICATION_JSON));
        assertEquals("Kỹ sư phần mềm", service.generate("Hướng nghiệp").orElseThrow());
        assertTrue(service.generate("Vượt giới hạn trong một phút").isEmpty());
        server.verify();
    }

    @ParameterizedTest
    @ValueSource(ints = {400, 401, 403, 404, 429, 500, 503})
    void fallsBackOnProviderFailure(int status) {
        server.expect(requestTo(ENDPOINT)).andRespond(withStatus(HttpStatusCode.valueOf(status)));
        assertTrue(service.generate("Học SQL Server").isEmpty());
        server.verify();
    }

    @ParameterizedTest
    @ValueSource(strings = {"invalid", "null", "{}", "{\"candidates\":[]}",
            "{\"candidates\":[{\"finishReason\":\"SAFETY\"}]}",
            "{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"  \"}]}}]}",
            "{\"candidates\":[{\"content\":{\"parts\":[{\"text\":53}]}}]}"})
    void fallsBackOnMalformedOrMissingContent(String body) {
        server.expect(requestTo(ENDPOINT)).andRespond(withSuccess(body, MediaType.APPLICATION_JSON));
        assertTrue(service.generate("Học Java").isEmpty());
        server.verify();
    }

    @Test
    void fallsBackOnReadTimeout() {
        server.expect(requestTo(ENDPOINT)).andRespond(withException(new SocketTimeoutException("mock timeout")));
        assertTrue(service.generate("Học Java").isEmpty());
        server.verify();
    }

    @Test
    void boundsGeneratedOutput() {
        String body = "{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"" + "a".repeat(5200)
                + "\"}]}}]}";
        server.expect(requestTo(ENDPOINT)).andRespond(withSuccess(body, MediaType.APPLICATION_JSON));
        assertTrue(service.generate("Học Java").isEmpty());
        server.verify();
    }
}
