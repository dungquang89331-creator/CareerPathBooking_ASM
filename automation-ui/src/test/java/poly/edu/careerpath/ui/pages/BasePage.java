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
        ConfigUtil.demoPause();
    }
    protected void click(By by) {
        WebElement element = wait.until(ExpectedConditions.elementToBeClickable(by));
        element.click();
        ConfigUtil.demoPause();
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
