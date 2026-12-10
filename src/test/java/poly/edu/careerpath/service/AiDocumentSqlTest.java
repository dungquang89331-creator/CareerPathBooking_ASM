package poly.edu.careerpath.service;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.annotation.Transactional;
import poly.edu.careerpath.CareerPathApplication;

import static org.junit.jupiter.api.Assertions.assertEquals;

@EnabledIfEnvironmentVariable(named = "RUN_SQL_INTEGRATION_TEST", matches = "true")
@SpringBootTest(classes = CareerPathApplication.class, properties = {"gemini.api.key=", "app.reminder.enabled=false"})
class AiDocumentSqlTest {
    @Autowired AiDocumentService documents;

    @Test
    @Transactional
    void importsVietnameseOnceInSqlTransaction() throws Exception {
        var file = new MockMultipartFile("file", "Hướng nghiệp kiểm thử.txt", "text/plain",
                "\uFEFFNội dung tiếng Việt cho kiểm thử khóa nhập tài liệu.".getBytes(StandardCharsets.UTF_8));
        assertEquals(1, documents.ingest(file));
        assertEquals(0, documents.ingest(file));
    }
}
