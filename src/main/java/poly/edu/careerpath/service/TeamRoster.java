package poly.edu.careerpath.service;

import java.util.List;
import java.util.function.Predicate;

/** Editorial project team, deliberately independent of bookable consultant accounts. */
public final class TeamRoster {
    private TeamRoster() {}
    public static final String IMAGE_DIR = "/images/consultants/";
    public static final String FALLBACK = IMAGE_DIR + "default-consultant.svg";
    private record Entry(String key, String name) {}
    private static final List<Entry> ENTRIES = List.of(
        new Entry("do-qui-hung", "Đỗ Quí Hưng"),
        new Entry("nguyen-quang-dung", "Nguyễn Quang Dũng"),
        new Entry("nguyen-trung-hau", "Nguyễn Trung Hậu"),
        new Entry("vo-duy-minh", "Võ Duy Minh"),
        new Entry("nguyen-quang-tu", "Nguyễn Quang Tú"),
        new Entry("nguyen-tuan-nghia", "Nguyễn Tuấn Nghĩa")
    );
    public record Member(String key, String name, String imagePath, boolean portraitAvailable) {
        public String getKey() { return key; }
        public String getName() { return name; }
        public String getImagePath() { return imagePath; }
        public boolean isPortraitAvailable() { return portraitAvailable; }
        public String getSpecialtyKey() { return "team." + key + ".specialty"; }
        public String getSummaryKey() { return "team." + key + ".summary"; }
        public String getBioKey() { return "team." + key + ".bio"; }
    }
    public static List<Member> members(Predicate<String> imageExists) {
        return ENTRIES.stream().map(e -> {
            String path = IMAGE_DIR + e.key() + ".png";
            boolean available = imageExists.test(path);
            return new Member(e.key(), e.name(), available ? path : FALLBACK, available);
        }).toList();
    }
}
