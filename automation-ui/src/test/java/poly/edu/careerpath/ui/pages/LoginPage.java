package poly.edu.careerpath.ui.pages;

import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.ExpectedConditions;

public class LoginPage extends BasePage {

    private final By form =
            By.cssSelector("form[action='/auth/login']");

    public LoginPage(WebDriver d, String base) {
        super(d, base);
    }

    public void login(String username, String password,
                      boolean bypass) {

        open("/auth/login");

        fill(By.name("username"), username);
        fill(By.name("password"), password);

        if (bypass) {
            serverValidation(form);
        }

        click(By.cssSelector(
                "form[action='/auth/login'] button[type='submit']"
        ));
    }

    public void logout() {

        By profile = By.cssSelector("details.cp-profile");

        By summary = By.cssSelector(
                "details.cp-profile summary"
        );

        By logoutButton = By.cssSelector(
                "details.cp-profile form[action='/auth/logout'] button[type='submit']"
        );

        // Cho trang web tai xong
        wait.until(d -> "complete".equals(
                ((JavascriptExecutor) d)
                        .executeScript("return document.readyState")
        ));

        WebElement menuSummary = wait.until(
                ExpectedConditions.presenceOfElementLocated(summary)
        );

        // Mo menu mobile neu can
        if (!menuSummary.isDisplayed()) {
            click(By.cssSelector("button[data-mobile-toggle]"));
        }

        // Kiem tra trang thai menu ho so
        wait.until(d -> {
            try {
                WebElement menu = d.findElement(profile);

                WebElement header =
                        menu.findElement(By.tagName("summary"));

                if (!header.isDisplayed()) {
                    return false;
                }

                // Chi mo menu khi dang dong
                if (!"true".equals(menu.getDomProperty("open"))) {
                    header.sendKeys(Keys.ENTER);
                    return false;
                }

                WebElement button = d.findElement(logoutButton);

                return button.isDisplayed() && button.isEnabled();

            } catch (StaleElementReferenceException
                     | ElementNotInteractableException
                     | NoSuchElementException e) {
                return false;
            }
        });

        // Dang xuat bang thao tac ban phim
        WebElement button = wait.until(
                ExpectedConditions.elementToBeClickable(logoutButton)
        );

        button.sendKeys(Keys.ENTER);
    }
}