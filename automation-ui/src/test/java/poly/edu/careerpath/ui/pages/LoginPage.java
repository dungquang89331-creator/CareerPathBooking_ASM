package poly.edu.careerpath.ui.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

public class LoginPage extends BasePage {
    private final By form=By.cssSelector("form[action='/auth/login']");
    public LoginPage(WebDriver d,String base){super(d,base);}
    public void login(String username,String password,boolean bypass){
        open("/auth/login");fill(By.name("username"),username);fill(By.name("password"),password);
        if(bypass)serverValidation(form);click(By.cssSelector("form[action='/auth/login'] button[type='submit']"));
    }
    public void logout() {
        By summary = By.cssSelector("details.cp-profile summary");
        if (!driver.findElement(summary).isDisplayed()) click(By.cssSelector("button[data-mobile-toggle]"));
        click(summary);
        click(By.cssSelector("details.cp-profile form[action='/auth/logout'] button[type='submit']"));
    }
}
