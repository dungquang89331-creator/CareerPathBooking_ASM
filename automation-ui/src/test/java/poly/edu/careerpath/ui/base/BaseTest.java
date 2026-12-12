package poly.edu.careerpath.ui.base;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.ITestResult;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.BeforeSuite;
import poly.edu.careerpath.ui.utils.ConfigUtil;
import poly.edu.careerpath.ui.utils.DriverFactory;
import poly.edu.careerpath.ui.utils.ScreenshotUtil;
import poly.edu.careerpath.ui.utils.TestData;
import poly.edu.careerpath.ui.utils.TestPaths;
import poly.edu.careerpath.ui.utils.WebsiteReady;

import java.net.URI;
import java.net.http.HttpResponse;
import java.time.Duration;

public abstract class BaseTest {
    protected WebDriver driver;
    protected String base;
    private static volatile String readyBase;

    // Compound Run starts both processes in parallel; wait once per suite before opening Chrome.
    @BeforeSuite(alwaysRun = true)
    public void waitForWebsite() {
        readyBase = null;
        TestPaths.prepareRun();
        String url = ConfigUtil.baseUrl();
        WebsiteReady.await(url, ConfigUtil.startupTimeoutSeconds());
        readyBase = url;
    }

    // Same lifecycle as section 5.3 of the guide, using TestNG annotations.
    @BeforeMethod(alwaysRun = true)
    public void setUp() {
        base = ConfigUtil.baseUrl();
        // Even if TestNG invokes an alwaysRun configuration after a failed suite setup,
        // do not open a browser against an unavailable or wrong website.
        if (!base.equals(readyBase)) {
            throw new IllegalStateException("Website readiness check did not pass; see the suite setup error.");
        }
        driver = DriverFactory.create();
        try {
            // Run a TestNG class/method: Chrome opens the real website automatically.
            System.out.println("[UI] Opening " + base + "/home/index");
            driver.get(base + "/home/index");
            new WebDriverWait(driver, Duration.ofSeconds(20))
                    .until(ExpectedConditions.presenceOfElementLocated(By.cssSelector("meta[name='cp-context']")));
            new WebDriverWait(driver, Duration.ofSeconds(20))
                    .until(ExpectedConditions.presenceOfElementLocated(By.cssSelector("main h1")));
            if (!URI.create(driver.getCurrentUrl()).getPath().equals("/home/index")) {
                throw new IllegalStateException("Unexpected homepage URL: " + driver.getCurrentUrl());
            }
            ConfigUtil.demoPause();
        } catch (RuntimeException e) {
            throw new IllegalStateException("Start CareerPathApplication with SQL Server first; verify "
                    + base + "/home/index. Then run this TestNG test again.", e);
        }
    }

    protected String password(String role) { return TestData.password(role); }
    protected String user(String role) { return TestData.username(role); }
    protected String unique() { return TestData.uniqueId(); }

    // The website exposes only a boolean marker; no DB credentials are disclosed.
    // Write tests are allowed on the isolated ASM database, never the ordinary database.
    protected void allowWrites() {
        if (!ConfigUtil.allowWrites()) throw new IllegalStateException("Write tests disabled; use the full suite on the ASM test database.");
        try {
            HttpResponse<String> response = WebsiteReady.get(base + "/system/status");
            if (response.statusCode() != 200 || !response.body().matches("(?s).*\"uiTestDatabase\"\\s*:\\s*true.*")) {
                throw new IllegalStateException("Run this website in local-demo with CareerPathBooking_ASM_TEST; import CareerPathBooking_ASM_TEST.sql and restart.");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt(); throw new IllegalStateException("Test interrupted", e);
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Cannot verify the ASM test database", e);
        }
    }

    protected void screenshot(String name) { ScreenshotUtil.save(driver, name); }

    @AfterMethod(alwaysRun = true)
    public void tearDown(ITestResult result) {
        if (driver == null) return;
        try {
            String description = result.getMethod().getDescription();
            String id = description == null ? "UI" : description.split(":", 2)[0];
            String status = result.isSuccess() ? "PASS" : result.getStatus() == ITestResult.SKIP ? "SKIP" : "FAIL";
            screenshot(id + "-" + result.getMethod().getMethodName() + "-" + status);
            ConfigUtil.beforeClose();
        } finally {
            try { driver.quit(); } finally { driver = null; }
        }
    }
}
