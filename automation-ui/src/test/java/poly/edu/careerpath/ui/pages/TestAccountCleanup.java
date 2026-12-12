package poly.edu.careerpath.ui.pages;

import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.ExpectedConditions;

/** Test-only cleanup through the existing Admin UI; never uses direct SQL. */
public final class TestAccountCleanup extends BasePage {
    public TestAccountCleanup(WebDriver driver, String base) { super(driver, base); }

    public void removeRegisteredCustomer(String id) {
        if (!id.matches("qa_[0-9a-f]{17}")) {
            throw new IllegalArgumentException("Refusing to delete a non-test username");
        }
        String email = id + "@example.test";
        String index = "/admin/account/index";
        By row = By.xpath("//main//tbody/tr[td[1]/strong[normalize-space(.)='" + id + "']]");
        open(index + "?keyword=" + id);
        awaitPath(index);
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector("main table")));
        WebElement account = wait.until(ExpectedConditions.visibilityOfElementLocated(row));
        var cells = account.findElements(By.tagName("td"));
        if (cells.size() < 6 || !email.equalsIgnoreCase(cells.get(2).getText().strip())
                || !"CUSTOMER".equals(cells.get(3).getText().strip())) {
            throw new IllegalStateException("Refusing cleanup: account ownership does not match " + id);
        }
        try {
            account.findElement(By.cssSelector("form[action='/admin/account/delete/" + id + "'] button[type='submit']"))
                    .sendKeys(Keys.ENTER);
        } catch (UnhandledAlertException pendingConfirm) {
            // Continue only after the expected confirm is located below.
        }
        wait.until(ExpectedConditions.alertIsPresent()).accept();
        wait.until(ExpectedConditions.stalenessOf(account));
        awaitPath(index);
        success();
        // A customer with booking history is disabled by the server, not deleted.
        // A freshly registered test account should have no such history.
        open(index + "?keyword=" + id);
        awaitPath(index);
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector("main table")));
        if (!driver.findElements(row).isEmpty()) {
            throw new IllegalStateException("Test account remains after cleanup: " + id);
        }
    }
}
