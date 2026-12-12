package poly.edu.careerpath.ui.pages;

import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.ExpectedConditions;
import poly.edu.careerpath.ui.utils.ConfigUtil;

/** CRUD Page Object for the actual consultation category administration page. */
public class CategoryPage extends BasePage {
    private static final String INDEX = "/admin/category/index";
    public CategoryPage(WebDriver driver, String base) { super(driver, base); }

    public void list() {
        open(INDEX); awaitPath(INDEX);
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector("main table")));
    }
    public void create(String id, String name, boolean bypass) {
        list();
        activate(By.cssSelector("a[href='/admin/category/create']"));
        awaitPath("/admin/category/create");
        fill(By.name("id"), id); fill(By.name("name"), name);
        if (bypass) serverValidation(By.cssSelector("form[action='/admin/category/save']"));
        save();
    }
    private void edit(String id) {
        list();
        activate(By.cssSelector("a[href='/admin/category/edit/" + safeId(id) + "']"));
        awaitPath("/admin/category/edit/" + id);
    }
    public boolean idReadOnly(String id) {
        edit(id);
        return Boolean.parseBoolean(wait.until(ExpectedConditions.visibilityOfElementLocated(By.name("id"))).getDomProperty("readOnly"));
    }
    public void rename(String id, String name) { edit(id); fill(By.name("name"), name); save(); }
    private void save() {
        submitAndWait(By.cssSelector("form[action='/admin/category/save']"),
                By.cssSelector("form[action='/admin/category/save'] button[type='submit']"));
    }
    private String safeId(String id) {
        if (!id.matches("[A-Za-z0-9_]+")) throw new IllegalArgumentException("Invalid test ID");
        return id;
    }
    private By row(String id) {
        return By.xpath("//main//tbody/tr[td[1]/strong[normalize-space(.)='" + safeId(id) + "']]");
    }
    public String name(String id) {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(row(id))).findElements(By.tagName("td")).get(1).getText();
    }
    public boolean exists(String id) { return !driver.findElements(row(id)).isEmpty(); }
    public boolean hasLinkedActivePackage(String id) {
        open("/consultation/list?category=" + safeId(id));
        awaitPath("/consultation/list");
        return !driver.findElements(By.cssSelector("main a[href*='/consultation/detail/']")).isEmpty();
    }
    public void delete(String id, boolean accept) {
        WebElement oldRow = wait.until(ExpectedConditions.visibilityOfElementLocated(row(id)));
        try {
            oldRow.findElement(By.cssSelector("form button[type='submit']")).sendKeys(Keys.ENTER);
        } catch (UnhandledAlertException pendingConfirm) {
            // WebDriver may report the expected modal before returning from Enter.
            // The following explicit alert wait still has to succeed.
        }
        Alert alert = wait.until(ExpectedConditions.alertIsPresent());
        ConfigUtil.demoPause();
        if (accept) {
            alert.accept();
            wait.until(ExpectedConditions.stalenessOf(oldRow));
            awaitPath(INDEX);
            wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector("main table")));
        } else {
            alert.dismiss();
            wait.until(ExpectedConditions.visibilityOfElementLocated(row(id)));
        }
        ConfigUtil.demoPause();
    }
}
