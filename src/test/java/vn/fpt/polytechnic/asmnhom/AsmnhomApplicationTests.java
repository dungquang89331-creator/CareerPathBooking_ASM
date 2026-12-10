package vn.fpt.polytechnic.asmnhom;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;

import static org.assertj.core.api.Assertions.assertThat;

@org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable(named="RUN_SQL_INTEGRATION_TEST", matches="true")
@SpringBootTest(classes=poly.edu.careerpath.CareerPathApplication.class,
        webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT)
class AsmnhomApplicationTests {
    @Autowired TestRestTemplate browser;

    @Test
    void contextLoads() {
    }

    @Test
    void firstGuestPageKeepsSessionIdOutOfUrls() {
        var page = browser.getForEntity("/home/index", String.class);
        assertThat(page.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(page.getHeaders().getFirst("Set-Cookie")).contains("JSESSIONID=");
        assertThat(page.getBody()).contains("name=\"cp-context\" content=\"/\"")
                .doesNotContain(";jsessionid=");
    }
}
