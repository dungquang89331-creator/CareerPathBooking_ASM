package poly.edu.careerpath.ui.utils;
import org.openqa.selenium.PageLoadStrategy;
import org.openqa.selenium.UnexpectedAlertBehaviour;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;

public final class DriverFactory {
    private DriverFactory() {}
    public static WebDriver create() {
        ChromeOptions options = new ChromeOptions();
        // Wait for DOM; explicit waits handle elements and modal confirmations.
        options.setPageLoadStrategy(PageLoadStrategy.EAGER);
        options.setUnhandledPromptBehaviour(UnexpectedAlertBehaviour.IGNORE);
        // Tests only use loopback URLs. Bypass the machine's HTTP proxy.
        options.addArguments("--no-proxy-server", "--disable-dev-shm-usage", "--force-prefers-reduced-motion");
        if (ConfigUtil.headless()) {
            options.addArguments("--headless=new", "--window-size=1440,1000");
        } else {
            options.addArguments("--start-maximized");
        }
        if (!System.getProperty("os.name").toLowerCase().contains("win")) options.addArguments("--no-sandbox");
        String browser = System.getenv("CHROME_BIN");
        if (browser != null && !browser.isBlank()) options.setBinary(browser);
        String driver = System.getenv("CHROMEDRIVER");
        if (driver != null && !driver.isBlank()) {
            if (!Files.isRegularFile(Path.of(driver))) throw new IllegalArgumentException("CHROMEDRIVER file not found: " + driver);
            System.setProperty("webdriver.chrome.driver", driver);
        }
        // Selenium Manager supplies a compatible driver when no explicit path is provided.
        WebDriver result = new ChromeDriver(options);
        result.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(60));
        return result;
    }
}
