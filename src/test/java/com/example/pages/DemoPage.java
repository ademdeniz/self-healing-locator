package com.example.pages;

import com.example.healing.SelfHealingDriver;
import com.example.locator.LocatorDefinition;
import com.example.locator.LocatorStrategy.Type;
import org.openqa.selenium.WebElement;

/**
 * Page Object for https://the-internet.herokuapp.com/login
 *
 * Each element has a primary locator plus 2-3 fallback strategies.
 * The self-healing driver will automatically try fallbacks if the
 * primary locator fails (e.g. after a DOM change or ID rename).
 */
public class DemoPage {

    private final SelfHealingDriver driver;
    private static final String URL = "https://the-internet.herokuapp.com/login";

    // --- Locator definitions with fallback chains ---

    private final LocatorDefinition usernameField = new LocatorDefinition("Username Field")
            .primary (Type.ID,    "username",                        1)
            .fallback(Type.NAME,  "username",                        2)
            .fallback(Type.CSS,   "input[type='text']",              3)
            .fallback(Type.XPATH, "//input[@placeholder='Username']",4);

    private final LocatorDefinition passwordField = new LocatorDefinition("Password Field")
            .primary (Type.ID,    "password",                        1)
            .fallback(Type.NAME,  "password",                        2)
            .fallback(Type.CSS,   "input[type='password']",          3)
            .fallback(Type.XPATH, "//input[@placeholder='Password']",4);

    private final LocatorDefinition loginButton = new LocatorDefinition("Login Button")
            .primary (Type.CSS,          "button[type='submit']",          1)
            .fallback(Type.XPATH,        "//button[@type='submit']",       2)
            .fallback(Type.TAG_AND_TEXT, "Login",                           3)
            .fallback(Type.XPATH,        "//i[contains(@class,'fa-sign-in')]/parent::button", 4);

    private final LocatorDefinition flashMessage = new LocatorDefinition("Flash Message")
            .primary (Type.ID,    "flash",                           1)
            .fallback(Type.CSS,   ".flash",                          2)
            .fallback(Type.CSS,   "[id*='flash']",                   3)
            .fallback(Type.XPATH, "//*[contains(@class,'flash')]",   4);

    private final LocatorDefinition logoutButton = new LocatorDefinition("Logout Button")
            .primary (Type.CSS,          "a[href='/logout']",        1)
            .fallback(Type.TAG_AND_TEXT, "Logout",                   2)
            .fallback(Type.XPATH,        "//a[contains(@href,'logout')]", 3);

    // --- Intentionally broken primary to demonstrate healing ---
    private final LocatorDefinition pageHeading = new LocatorDefinition("Page Heading")
            .primary (Type.ID,    "broken-id-that-does-not-exist",   1)   // will fail → triggers healing
            .fallback(Type.CSS,   "h2",                              2)
            .fallback(Type.XPATH, "//h2",                            3)
            .fallback(Type.TAG_AND_TEXT, "Login Page",               4);

    public DemoPage(SelfHealingDriver driver) {
        this.driver = driver;
    }

    public DemoPage open() {
        driver.get(URL);
        return this;
    }

    public void enterUsername(String username) {
        WebElement el = driver.findElement(usernameField);
        el.clear();
        el.sendKeys(username);
    }

    public void enterPassword(String password) {
        WebElement el = driver.findElement(passwordField);
        el.clear();
        el.sendKeys(password);
    }

    public void clickLogin() {
        driver.findElement(loginButton).click();
    }

    public String getFlashMessage() {
        return driver.findElement(flashMessage).getText().trim();
    }

    public boolean isLogoutVisible() {
        try {
            return driver.findElement(logoutButton).isDisplayed();
        } catch (Exception e) {
            return false;
        }
    }

    /** Uses the intentionally broken primary to demonstrate self-healing. */
    public String getHeadingText() {
        return driver.findElement(pageHeading).getText().trim();
    }
}
