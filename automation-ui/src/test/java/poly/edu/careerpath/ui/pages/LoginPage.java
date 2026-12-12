package poly.edu.careerpath.ui.pages;
import org.openqa.selenium.interactions.Actions;

import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.ExpectedConditions;

public class LoginPage extends BasePage {
    private static final By FORM = By.cssSelector("form[action='/auth/login']");
    private static final By PROFILE = By.cssSelector("details.cp-profile");
    private static final By SUMMARY = By.cssSelector("details.cp-profile summary");
    private static final By LOGOUT_FORM = By.cssSelector("details.cp-profile form[action='/auth/logout']");
    private static final By LOGOUT_BUTTON = By.cssSelector("details.cp-profile form[action='/auth/logout'] button[type='submit']");

    public LoginPage(WebDriver driver, String base) { super(driver, base); }

    public void login(String username, String password, boolean bypass) {
        open("/auth/login");
        fill(By.name("username"), username);
        fill(By.name("password"), password);
        if (bypass) serverValidation(FORM);
        submitAndWait(FORM, By.cssSelector("form[action='/auth/login'] button[type='submit']"));
    }

    public void logout() {

        JavascriptExecutor js = (JavascriptExecutor) driver;

        wait.until(d -> "complete".equals(
                js.executeScript("return document.readyState")
        ));

        WebElement summary = wait.until(
                ExpectedConditions.presenceOfElementLocated(SUMMARY)
        );

        // Mo menu mobile neu can
        if (!summary.isDisplayed()) {
            WebElement mobile = wait.until(
                    ExpectedConditions.elementToBeClickable(
                            By.cssSelector("button[data-mobile-toggle]")
                    )
            );

            js.executeScript("""
                if (arguments[0].getAttribute('aria-expanded') !== 'true') {
                    arguments[0].click();
                }
                """, mobile);
        }

        wait.until(
                ExpectedConditions.visibilityOfElementLocated(SUMMARY)
        );

        WebElement form = wait.until(
                ExpectedConditions.presenceOfElementLocated(LOGOUT_FORM)
        );

        // Mo menu va nhan Logout trong cung mot lan thuc thi
        wait.until(d -> Boolean.TRUE.equals(js.executeScript("""
            const menu = arguments[0];
            const summary = arguments[1];
            const button = arguments[2];

            if (!menu.open) {
                summary.click();
            }

            const rect = button.getBoundingClientRect();
            const style = getComputedStyle(button);

            if (!menu.open || button.disabled
                    || rect.width <= 0
                    || rect.height <= 0
                    || style.visibility !== 'visible') {
                return false;
            }

            button.click();
            return true;
            """,
                d.findElement(PROFILE),
                d.findElement(SUMMARY),
                d.findElement(LOGOUT_BUTTON)
        )));

        // Cho form cu bien mat
        wait.until(ExpectedConditions.stalenessOf(form));

        // Kiem tra da chuyen ve trang dang nhap
        awaitPath("/auth/login");
    }
}
