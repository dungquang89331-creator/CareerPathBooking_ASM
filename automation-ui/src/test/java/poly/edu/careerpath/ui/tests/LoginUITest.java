package poly.edu.careerpath.ui.tests;

import org.openqa.selenium.*;
import org.testng.annotations.Listeners;
import org.testng.annotations.Test;
import poly.edu.careerpath.ui.base.BaseTest;
import poly.edu.careerpath.ui.listeners.UiResultListener;
import poly.edu.careerpath.ui.pages.*;
import static org.testng.Assert.*;

@Listeners(UiResultListener.class)
public class LoginUITest extends BaseTest {
    @Test(groups={"smoke","auth"},description="UI-002")
    public void customerLogin(){
        LoginPage p=new LoginPage(driver,base);
        p.login(user("student"),password("student"),false);
        p.awaitPath("/home/index");
        p.open("/account/profile");
        p.awaitPath("/account/profile");
        assertFalse(driver.findElements(By.name("fullname")).isEmpty());
    }

    @Test(groups={"smoke","auth"},description="UI-003")
    public void adminLogin(){
        LoginPage p=new LoginPage(driver,base);
        p.login(user("admin"),password("admin"),false);
        p.awaitPath("/admin/dashboard");
        new CategoryPage(driver,base).list();
    }

    @Test(groups={"auth"},description="UI-004")
    public void badPassword(){
        LoginPage p=new LoginPage(driver,base);
        p.login(user("student"),"qa_wrong_password",false);
        p.awaitPath("/auth/login");
        assertFalse(p.error().isBlank());
    }

    @Test(groups={"auth"},description="UI-005")
    public void emptyUsername(){
        LoginPage p=new LoginPage(driver,base);
        p.login("",password("student"),true);
        p.awaitPath("/auth/login");
        assertTrue(p.fieldError("username"));
    }

    @Test(groups={"smoke","auth"},description="UI-015")
    public void consultantLogin(){
        LoginPage p=new LoginPage(driver,base);
        p.login(user("consultant"),password("consultant"),false);
        p.awaitPath("/consultant/schedule");
        p.open("/consultant/students");
        p.awaitPath("/consultant/students");
        assertFalse(driver.findElements(By.cssSelector("main form input[name='keyword']")).isEmpty());
    }

    @Test(groups = {"auth"}, description = "UI-017")
    public void logout() {
        LoginPage p = new LoginPage(driver, base);

        System.out.println("Buoc 1: Dang nhap");
        p.login(user("student"), password("student"), false);
        p.awaitPath("/home/index");

        System.out.println("Buoc 2: Mo trang ho so");
        p.open("/account/profile");
        p.awaitPath("/account/profile");

        System.out.println("Buoc 3: Thuc hien dang xuat");
        p.logout();

        System.out.println("Buoc 4: Kiem tra chuyen huong");
        p.awaitPath("/auth/login");

        System.out.println("Buoc 5: Truy cap lai ho so");
        p.open("/account/profile");
        p.awaitPath("/auth/login");

        System.out.println("UI-017: PASS");
    }
}
