package poly.edu.careerpath.ui.tests;

import org.openqa.selenium.*;
import org.testng.annotations.Listeners;
import org.testng.annotations.Test;
import poly.edu.careerpath.ui.base.BaseTest;
import poly.edu.careerpath.ui.listeners.UiResultListener;
import poly.edu.careerpath.ui.pages.*;
import poly.edu.careerpath.ui.utils.DriverFactory;
import static org.testng.Assert.*;

@Listeners(UiResultListener.class)
public class RegisterUITest extends BaseTest {
    @Test(groups={"auth"},description="UI-006")
    public void registerAndLogin(){
        allowWrites();
        String id=unique();
        String email=id+"@example.test";
        System.out.println("[UI-006] Test account: " + id);
        boolean created=false;
        Throwable originalFailure=null;
        try {
            RegisterPage p=new RegisterPage(driver,base);
            p.register(id,"Sinh Vien QA",email,"QApass123","QApass123",false);
            p.awaitPath("/auth/login");
            assertTrue(p.success().contains("Đăng ký thành công"), "Registration must succeed");
            created=true;
            screenshot("UI-006-register");
            new LoginPage(driver,base).login(id,"QApass123",false);
            p.awaitPath("/home/index");
            p.open("/account/profile");
            p.awaitPath("/account/profile");
            assertEquals(driver.findElement(By.name("email")).getDomProperty("value"),email);
        } catch (RuntimeException | AssertionError failure) {
            originalFailure=failure;
            throw failure;
        } finally {
            if (created) {
                // Clean only an account that this test successfully created.
                // A second browser preserves the original test's screenshot.
                WebDriver cleanupDriver=null;
                try {
                    allowWrites();
                    cleanupDriver=DriverFactory.create();
                    LoginPage admin=new LoginPage(cleanupDriver,base);
                    admin.login(user("admin"),password("admin"),false);
                    admin.awaitPath("/admin/dashboard");
                    new TestAccountCleanup(cleanupDriver,base).removeRegisteredCustomer(id);
                } catch (RuntimeException | AssertionError cleanupError) {
                    System.err.println("[UI-006] Cleanup required for " + id);
                    if (originalFailure != null) originalFailure.addSuppressed(cleanupError);
                    else throw cleanupError;
                } finally {
                    if (cleanupDriver != null) cleanupDriver.quit();
                }
            } else {
                System.err.println("[UI-006] Registration not confirmed; no automatic deletion. Check " + id);
            }
        }
    }

    @Test(groups = {"auth"}, description = "UI-007")
    public void duplicateUser() {
        allowWrites();

        RegisterPage p = new RegisterPage(driver, base);

        p.register(
                user("student"),
                "Sinh Vien QA",
                unique() + "@example.test",
                "QApass123",
                "QApass123",
                false
        );

        assertSignupError(p, "Tên tài khoản đã tồn tại.");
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

    @Test(groups = {"auth"}, description = "UI-009")
    public void mismatchedConfirm() {
        allowWrites();

        String id = unique();
        RegisterPage p = new RegisterPage(driver, base);

        p.register(
                id,
                "Sinh Vien QA",
                id + "@example.test",
                "QApass123",
                "QApass456",
                false
        );

        assertSignupError(p, "Mật khẩu xác nhận không khớp.");
    }

    private void assertSignupError(RegisterPage p, String expected) {
        String actualUrl = driver.getCurrentUrl();

        System.out.println("URL thuc te: " + actualUrl);

        assertEquals(
                java.net.URI.create(actualUrl).getPath(),
                "/account/sign-up",
                "Website chuyen sai duong dan"
        );

        String actual = p.error().replace("✕", "").trim();

        System.out.println("Expected: " + expected);
        System.out.println("Actual: " + actual);

        assertEquals(actual, expected);
    }
}
