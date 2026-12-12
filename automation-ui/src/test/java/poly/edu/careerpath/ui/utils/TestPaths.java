package poly.edu.careerpath.ui.utils;

import java.nio.file.Files;
import java.nio.file.Path;
import java.io.IOException;
import java.util.UUID;

public final class TestPaths {
    private TestPaths() {}
    // A direct TestNG run (without mvn clean) must not reuse old screenshots or TSV.
    public static void prepareRun() {
        Path target = target();
        Path archive = target.resolve("previous-runs").resolve(UUID.randomUUID().toString());
        try {
            for (String name : new String[]{"screenshots", "ui-results.tsv"}) {
                Path old = target.resolve(name);
                if (Files.exists(old)) {
                    Files.createDirectories(archive);
                    Files.move(old, archive.resolve(name));
                }
            }
        } catch (IOException ex) {
            throw new IllegalStateException("Cannot isolate evidence from previous TestNG run", ex);
        }
    }
    // IntelliJ may use the web project or the UI Maven module as working directory.
    public static Path target() {
        Path cwd = Path.of("").toAbsolutePath();
        Path child = cwd.resolve("automation-ui");
        return (Files.isRegularFile(child.resolve("pom.xml")) ? child : cwd).resolve("target");
    }
}
