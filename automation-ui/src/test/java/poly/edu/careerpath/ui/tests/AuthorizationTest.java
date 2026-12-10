package poly.edu.careerpath.ui.tests;

import org.openqa.selenium.*;
import org.testng.annotations.Listeners;
import org.testng.annotations.Test;
import poly.edu.careerpath.ui.base.BaseTest;
import poly.edu.careerpath.ui.listeners.UiResultListener;
import poly.edu.careerpath.ui.pages.*;
import static org.testng.Assert.*;

@Listeners(UiResultListener.class)
public class AuthorizationTest extends BaseTest {
    @Test(groups={"security"},description="UI-010")
    public void customerDeniedAdmin(){
        LoginPage p=new LoginPage(driver,base);
        p.login(user("student"),password("student"),false);
        p.awaitPath("/home/index");
        p.open("/admin/category/index");
        p.awaitPath("/auth/access-denied");
        assertFalse(driver.getCurrentUrl().contains("/admin/category"));
    }

    @Test(groups={"security"},description="UI-016")
    public void guestDeniedAdmin(){
        BasePage p=new BasePage(driver,base);
        p.open("/admin/category/index");
        p.awaitPath("/auth/login");
        assertTrue(driver.findElement(By.name("username")).isDisplayed());
    }

    @Test(groups={"security"},description="UI-018")
    public void customerDeniedStudentManagement(){
        LoginPage p=new LoginPage(driver,base);
        p.login(user("student"),password("student"),false);
        p.awaitPath("/home/index");
        p.open("/consultant/students");
        p.awaitPath("/auth/access-denied");
    }

    @Test(groups={"catalog"},description="UI-019")
    public void consultantOfferRedirect(){
        LoginPage p=new LoginPage(driver,base);
        p.login(user("consultant"),password("consultant"),false);
        p.awaitPath("/consultant/schedule");
        p.open("/consultation/offers");
        p.awaitPath("/consultation/list");
    }

    @Test(groups={"security"},description="UI-020")
    public void consultantCannotOpenAdmin(){
        LoginPage p=new LoginPage(driver,base);
        p.login(user("consultant"),password("consultant"),false);
        p.awaitPath("/consultant/schedule");
        p.open("/admin/category/index");
        p.awaitPath("/auth/access-denied");
    }
}
