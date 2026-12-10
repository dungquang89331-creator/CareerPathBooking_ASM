package poly.edu.careerpath.ui.utils;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import java.nio.file.*;

public final class ScreenshotUtil {
    private ScreenshotUtil() {}
    public static void save(WebDriver driver, String name) {
        if (driver == null) return;
        try {
            Path file = TestPaths.target().resolve("screenshots").resolve(name + ".png");
            Files.createDirectories(file.getParent());
            Files.write(file, ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES));
        } catch (Exception e) {
            System.err.println("Screenshot unavailable: " + e.getMessage());
        }
    }
}
