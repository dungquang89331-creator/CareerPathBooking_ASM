package poly.edu.careerpath.ui.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

public class RegisterPage extends BasePage {
    private final By form = By.cssSelector("form[action='/account/sign-up']");

    public RegisterPage(WebDriver d, String base) {
        super(d, base);
    }

    public void register(String user, String full, String email, String password, String confirm, boolean bypass) {
        open("/account/sign-up");
        fill(By.name("username"), user);
        fill(By.name("fullname"), full);
        fill(By.name("email"), email);
        fill(By.name("password"), password);
        fill(By.name("confirmPassword"), confirm);
        if (bypass) serverValidation(form);
        click(By.cssSelector("form[action='/account/sign-up'] button[type='submit']"));
    }
}
