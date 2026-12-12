package poly.edu.careerpath.ui.tests;

import org.openqa.selenium.*;
import org.testng.annotations.Listeners;
import org.testng.annotations.Test;
import poly.edu.careerpath.ui.base.BaseTest;
import poly.edu.careerpath.ui.listeners.UiResultListener;
import poly.edu.careerpath.ui.pages.*;
import static org.testng.Assert.*;

@Listeners(UiResultListener.class)
public class RegisterUITest extends BaseTest {
    @Test(groups={"auth"},description="UI-006")
    public void registerAndLogin(){
        allowWrites();
        String id=unique();
        RegisterPage p=new RegisterPage(driver,base);
        p.register(id,"Sinh Vien QA",id+"@example.test","QApass123","QApass123",false);
        p.awaitPath("/auth/login");
        assertFalse(p.success().isBlank());
        screenshot("UI-006-register");
        new LoginPage(driver,base).login(id,"QApass123",false);
        p.awaitPath("/home/index");
        p.open("/account/profile");
        p.awaitPath("/account/profile");
        assertEquals(driver.findElement(By.name("email")).getDomProperty("value"),id+"@example.test");
    }

    @Test(groups={"auth"},description="UI-007")
    public void duplicateUser(){
        allowWrites();
        RegisterPage p=new RegisterPage(driver,base);
        p.register(user("student"),"Sinh Vien QAN",unique()+"@example.test","QApass123","QApass123",false);
        p.awaitPath("/account/sign-up");
        assertFalse(p.error().isBlank());
    }

    @Test(groups={"auth"},description="UI-008")
    public void invalidEmail(){
        allowWrites();
        String id=unique();
        RegisterPage p=new RegisterPage(driver,base);
        p.register(id,"Sinh Vien QA","not-an-email","QApass123","QApass123",true);
        p.awaitPath("/account/sign-up");
        assertTrue(p.fieldError("email"));
    }

    @Test(groups={"auth"},description="UI-009")
    public void mismatchedConfirm(){
        allowWrites();
        String id=unique();
        RegisterPage p=new RegisterPage(driver,base);
        p.register(id,"Sinh Vien QAN",id+"@example.test","QApass123","QApass456",false);
        p.awaitPath("/account/sign-up");
        assertFalse(p.error().isBlank());
    }
}
