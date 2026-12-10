package poly.edu.careerpath.service;

import java.util.Locale;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import poly.edu.careerpath.CareerPathApplication;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "RUN_SQL_INTEGRATION_TEST", matches = "true")
@SpringBootTest(classes = CareerPathApplication.class, properties = {"gemini.api.key=", "app.reminder.enabled=false"})
class AssistantKnowledgeSmokeTest {
    @Autowired AssistantService assistant;

    @ParameterizedTest(name = "{index} {0}")
    @CsvFileSource(resources = "/assistant-cases.tsv", delimiter = '|', numLinesToSkip = 1)
    void answersAgainstImportedCatalog(String question, String mode, String expected) {
        var result = assistant.answer(question, "");
        assertEquals(mode, result.get("mode"), () -> result.toString());
        String evidence = result.get("reply") + " " + result.getOrDefault("sources", "");
        assertTrue(evidence.toLowerCase(Locale.ROOT).contains(expected.toLowerCase(Locale.ROOT)),
                () -> "Expected " + expected + " in " + evidence);
    }

    @Test
    void followUpUsesCurrentPriceAndDuration() {
        var result = assistant.answer("Gói này giá bao nhiêu?", "Gói Review CV và Portfolio");
        assertTrue(result.get("reply").toString().contains("249.000"));
        assertTrue(result.get("reply").toString().contains("45 phút"));
    }

    @Test
    void unrelatedTopicDoesNotUsePreviousCatalogQuestion() {
        var result = assistant.answer("NLP là gì?", "Gói Review CV và Portfolio");
        assertEquals("local-rag", result.get("mode"));
    }
}
