package poly.edu.careerpath.ui.tests;

import org.openqa.selenium.*;
import org.testng.annotations.Listeners;
import org.testng.annotations.Test;
import poly.edu.careerpath.ui.base.BaseTest;
import poly.edu.careerpath.ui.listeners.UiResultListener;
import poly.edu.careerpath.ui.pages.*;
import static org.testng.Assert.*;

@Listeners(UiResultListener.class)
public class SmokeTest extends BaseTest {
    @Test(groups={"smoke","auth"},description="UI-001")
    public void home(){
        BasePage p=new BasePage(driver,base);
        p.open("/home/index");
        p.awaitPath("/home/index");
        assertFalse(driver.findElements(By.cssSelector("main")).isEmpty());
        assertFalse(driver.findElements(By.cssSelector("main h1")).isEmpty());
    }

    @Test(groups={"smoke","catalog"},description="UI-011")
    public void publicCatalog(){
        BasePage p=new BasePage(driver,base);
        p.open("/consultation/list");
        p.awaitPath("/consultation/list");
        assertFalse(driver.findElements(By.cssSelector("a[href*='/consultation/detail/']")).isEmpty());
    }
}
