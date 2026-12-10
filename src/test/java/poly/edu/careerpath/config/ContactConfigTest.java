package poly.edu.careerpath.config;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class ContactConfigTest {
 @Test void rejectsPlaceholderAndBlankEmail(){assertEquals("",GlobalModel.contactEmail("careerpath@example.invalid"));assertEquals("",GlobalModel.contactEmail("admin@careerpath.demo"));assertEquals("",GlobalModel.contactEmail(null));}
 @Test void acceptsConfiguredEmail(){assertEquals("team@example.com",GlobalModel.contactEmail(" team@example.com "));}
 @Test void rejectsGenericAndUnsafeUrl(){assertEquals("",GlobalModel.contactUrl("https://www.facebook.com/"));assertEquals("",GlobalModel.contactUrl("javascript:alert(1)"));assertEquals("",GlobalModel.contactUrl("https://example.invalid/page"));}
 @Test void acceptsConfiguredHttpsUrl(){assertEquals("https://www.facebook.com/careerpath",GlobalModel.contactUrl("https://www.facebook.com/careerpath"));}
}
