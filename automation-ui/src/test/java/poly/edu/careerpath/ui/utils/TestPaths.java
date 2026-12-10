package poly.edu.careerpath.ui.utils;

import java.nio.file.Files;
import java.nio.file.Path;

public final class TestPaths {
    private TestPaths() {}
    // IntelliJ may use the web project or the UI Maven module as working directory.
    public static Path target() {
        Path cwd = Path.of("").toAbsolutePath();
        Path child = cwd.resolve("automation-ui");
        return (Files.isRegularFile(child.resolve("pom.xml")) ? child : cwd).resolve("target");
    }
}
