package poly.edu.careerpath;

import org.junit.jupiter.api.Test;
import poly.edu.careerpath.service.TeamRoster;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;
import static org.junit.jupiter.api.Assertions.*;

class ProfessionalProfileTest {
    @Test void allSixProfilesHaveCompleteBilingualData() {
        for (Locale locale : List.of(Locale.forLanguageTag("vi"), Locale.ENGLISH)) {
            var bundle = ResourceBundle.getBundle("messages", locale);
            assertEquals("Cao đẳng FPT Polytechnic", bundle.getString("team.profile.school"));
            var members = TeamRoster.members(path -> true);
            assertEquals(6, members.size());
            var years = List.of("4", "5", "4", "5", "3", "4");
            for (int i = 0; i < members.size(); i++) {
                var member = members.get(i);
                String prefix = "team." + member.key() + ".profile.";
                assertEquals(years.get(i), bundle.getString(prefix + "years"));
                for (String field : List.of("title", "about", "areas", "history", "motto", "objective", "skills")) {
                    assertFalse(bundle.getString(prefix + field).isBlank(), prefix + field);
                }
                for (String field : List.of("areas", "history", "skills")) {
                    assertTrue(bundle.getString(prefix + field).split("\\|").length >= 3, prefix + field);
                }
                assertEquals(TeamRoster.IMAGE_DIR + member.key() + ".png", member.imagePath());
            }
            assertFalse(bundle.getString("team.profile.demo").isBlank());
        }
    }
}
