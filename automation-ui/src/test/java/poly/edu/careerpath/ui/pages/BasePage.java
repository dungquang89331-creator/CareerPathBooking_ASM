package poly.edu.careerpath.ui.pages;

import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import poly.edu.careerpath.ui.utils.ConfigUtil;
import java.time.Duration;
import java.net.URI;

public class BasePage {
    protected final WebDriver driver;
    protected final WebDriverWait wait;
    protected final String base;
    public BasePage(WebDriver driver, String base) {
        this.driver = driver; this.base = base;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(25));
    }
    public void open(String path) {
        driver.get(base + path);
        wait.until(d -> ((JavascriptExecutor) d).executeScript("return document.readyState").toString().matches("interactive|complete"));
        ConfigUtil.demoPause();
    }
    protected void fill(By by, String value) {
        WebElement element = wait.until(ExpectedConditions.visibilityOfElementLocated(by));
        element.clear();
        if (!value.isEmpty()) element.sendKeys(value);
        // Detect lost or incomplete input before submitting a real form.
        wait.until(d -> value.equals(d.findElement(by).getDomProperty("value")));
        ConfigUtil.demoPause();
    }
    protected void click(By by) {
        WebElement element = wait.until(ExpectedConditions.elementToBeClickable(by));
        element.click();
        ConfigUtil.demoPause();
    }
    // Keyboard activation is a real browser interaction and is not affected by
    // floating widgets or pointerenter/pointerleave on the navigation menu.
    protected void activate(By by) {
        wait.until(ExpectedConditions.elementToBeClickable(by)).sendKeys(Keys.ENTER);
        ConfigUtil.demoPause();
    }
    protected void submitAndWait(By form, By submitButton) {
        WebElement original = wait.until(ExpectedConditions.presenceOfElementLocated(form));
        // For valid-input cases, report the invalid field instead of silently
        // timing out. Only explicit server-validation tests use noValidate.
        String invalid = String.valueOf(((JavascriptExecutor) driver).executeScript(
                "return arguments[0].noValidate ? '' : Array.from(arguments[0].elements)"
                + ".filter(e => e.willValidate && !e.validity.valid).map(e => e.name).join(', ')", original));
        if (!invalid.isBlank()) throw new IllegalStateException("Native validation blocked form fields: " + invalid);
        activate(submitButton);
        // A negative test can return the same URL. Wait for a new document,
        // not just the old path, so an old flash/error cannot satisfy a test.
        wait.until(ExpectedConditions.stalenessOf(original));
        wait.until(d -> "complete".equals(((JavascriptExecutor) d).executeScript("return document.readyState")));
    }
    public void awaitPath(String path) {
        wait.until(d -> URI.create(d.getCurrentUrl()).getPath().equals(path));
        wait.until(d -> ((JavascriptExecutor) d).executeScript("return document.readyState").toString().matches("interactive|complete"));
    }
    public String error() {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".alert.error"))).getText();
    }
    public String success() {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(".alert.success"))).getText();
    }
    public boolean fieldError(String name) {
        return wait.until(d -> d.findElements(By.cssSelector("input[name='" + name + "'] + .field-error")).stream()
                .anyMatch(e -> e.isDisplayed() && !e.getText().isBlank()));
    }
    // Only server-validation negative tests bypass native validation. CSRF remains enabled.
    protected void serverValidation(By form) {
        ((JavascriptExecutor) driver).executeScript("arguments[0].noValidate=true", wait.until(ExpectedConditions.presenceOfElementLocated(form)));
    }
}
