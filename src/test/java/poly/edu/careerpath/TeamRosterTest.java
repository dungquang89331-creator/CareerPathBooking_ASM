package poly.edu.careerpath;

import org.junit.jupiter.api.Test;
import poly.edu.careerpath.service.TeamRoster;
import java.util.List;
import java.util.ResourceBundle;
import java.util.Locale;
import static org.junit.jupiter.api.Assertions.*;

class TeamRosterTest {
    @Test void sixMembersInRequestedOrder() {
        var members = TeamRoster.members(path -> false);
        assertEquals(List.of("Đỗ Quí Hưng", "Nguyễn Quang Dũng", "Nguyễn Trung Hậu", "Võ Duy Minh", "Nguyễn Quang Tú", "Nguyễn Tuấn Nghĩa"), members.stream().map(TeamRoster.Member::name).toList());
        assertEquals(6, members.stream().map(TeamRoster.Member::key).distinct().count());
    }
    @Test void missingPortraitsUseFallback() {
        var members = TeamRoster.members(path -> false);
        assertTrue(members.stream().noneMatch(TeamRoster.Member::portraitAvailable));
        assertTrue(members.stream().allMatch(m -> m.imagePath().equals(TeamRoster.FALLBACK)));
    }
    @Test void onePortraitDoesNotGetAssignedToAnotherPerson() {
        var members = TeamRoster.members(path -> path.endsWith("nguyen-quang-tu.png"));
        assertTrue(members.get(4).portraitAvailable());
        assertEquals("/images/consultants/nguyen-quang-tu.png", members.get(4).imagePath());
        assertEquals(1, members.stream().filter(TeamRoster.Member::portraitAvailable).count());
    }
    @Test void allPortraitsUseUniquePaths() {
        var members = TeamRoster.members(path -> true);
        assertEquals(6, members.stream().map(TeamRoster.Member::imagePath).distinct().count());
    }
    @Test void bothLanguagesHaveAllProfileMessages() {
        for (var locale : List.of(Locale.forLanguageTag("vi"), Locale.ENGLISH)) {
            var bundle = ResourceBundle.getBundle("messages", locale);
            for (var member : TeamRoster.members(path -> false)) {
                for (var key : List.of(member.getSpecialtyKey(), member.getSummaryKey(), member.getBioKey())) {
                    assertTrue(bundle.containsKey(key), key);
                    assertFalse(bundle.getString(key).isBlank(), key);
                }
            }
        }
    }
}
