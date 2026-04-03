package com.example.utils;

import com.example.healing.HealingReport;
import com.example.healing.LocatorCache;
import com.example.healing.SelfHealingDriver;
import io.github.bonigarcia.wdm.WebDriverManager;
import io.qameta.allure.Attachment;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.testng.ITestResult;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.AfterSuite;
import org.testng.annotations.BeforeMethod;

public abstract class BaseTest {

    protected SelfHealingDriver healingDriver;
    protected WebDriver         driver;

    @BeforeMethod(alwaysRun = true)
    public void setUp() {
        WebDriverManager.chromedriver().setup();
        ChromeOptions opts = new ChromeOptions();
        opts.addArguments("--headless=new", "--no-sandbox",
                "--disable-dev-shm-usage", "--window-size=1920,1080");
        driver = new ChromeDriver(opts);
        healingDriver = new SelfHealingDriver(driver, 8);
    }

    @AfterMethod(alwaysRun = true)
    public void tearDown(ITestResult result) {
        if (result.getStatus() == ITestResult.FAILURE) {
            captureScreenshot(result.getName());
        }
        if (driver != null) driver.quit();
    }

    @AfterSuite(alwaysRun = true)
    public void printHealingReport() throws Exception {
        HealingReport.getInstance().printSummary();
        HealingReport.getInstance().exportHtml("healing-report.html");
        LocatorCache.clear();
    }

    @Attachment(value = "Screenshot: {testName}", type = "image/png")
    private byte[] captureScreenshot(String testName) {
        try {
            return ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES);
        } catch (Exception e) {
            return new byte[0];
        }
    }
}
