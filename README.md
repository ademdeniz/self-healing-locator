# self-healing-locator

> A Selenium framework module that automatically falls back to alternative locator strategies when a primary locator fails — keeping tests green through DOM changes without manual maintenance.

![Java](https://img.shields.io/badge/Java-21-orange?logo=java)
![Selenium](https://img.shields.io/badge/Selenium-4.x-blue?logo=selenium)
![TestNG](https://img.shields.io/badge/TestNG-7.9-red)
![Allure](https://img.shields.io/badge/Report-Allure-brightgreen)
![License](https://img.shields.io/badge/license-MIT-lightgrey)

---

## The Problem

A developer renames `id="login-btn"` to `id="btn-login"`. Your test breaks. You spend 30 minutes hunting down which locator changed and updating the POM.

Multiply that by a team of engineers, a fast-moving codebase, and 500 test cases — and locator maintenance becomes a full-time job.

Self-healing locators solve this by defining a **fallback chain** per element. When the primary locator fails, the engine silently tries the next strategy, then the next, until it finds the element — or exhausts all options.

---

## How It Works

```
Primary fails → try fallback 1 → try fallback 2 → try fallback N
                                                         ↓
                                               Cache winning strategy
                                               Log heal event
                                               Suggest locator update
```

1. **Define a locator chain** — one primary + N fallbacks per element
2. **SelfHealingDriver** intercepts `findElement()` calls and walks the chain
3. **LocatorCache** stores the winning strategy so future lookups skip the retry cost
4. **HealingReport** logs every heal event and generates an HTML report showing which locators need updating

---

## Core Components

| Class | Responsibility |
|---|---|
| `LocatorStrategy` | A single `By` locator with a type (ID, CSS, XPath, text, etc.) and priority |
| `LocatorDefinition` | All known strategies for one element, sorted by priority |
| `SelfHealingDriver` | WebDriver wrapper — intercepts lookups, walks fallback chain, caches wins |
| `LocatorCache` | In-memory map of healed strategies per element name |
| `HealingResult` | Outcome of a single lookup: PRIMARY_SUCCESS / HEALED / FAILED |
| `HealingReport` | Singleton — collects all healing events, prints summary, exports HTML |

---

## Usage

### 1. Define locators with fallbacks

```java
LocatorDefinition loginButton = new LocatorDefinition("Login Button")
    .primary (Type.ID,           "login-btn",                    1)
    .fallback(Type.CSS,          "button.login",                 2)
    .fallback(Type.XPATH,        "//button[@data-qa='login']",   3)
    .fallback(Type.TAG_AND_TEXT, "Log In",                       4);
```

### 2. Use SelfHealingDriver instead of WebDriver directly

```java
SelfHealingDriver driver = new SelfHealingDriver(new ChromeDriver(), 10);
WebElement btn = driver.findElement(loginButton);
btn.click();
```

### 3. Print the healing summary after your suite

```java
HealingReport.getInstance().printSummary();
HealingReport.getInstance().exportHtml("healing-report.html");
```

### Output

```
╔══════════════════════════════════════╗
║       Self-Healing Locator Report     ║
╚══════════════════════════════════════╝
  Total lookups : 8
  ✓ Primary OK  : 6
  ⚕ Healed      : 1
  ✗ Failed      : 0

  Healed elements:
    • Page Heading     primary: ID("broken-id-that-does-not-exist")   healed with: CSS("h2")

  ⚠ Update these locators in your POM to avoid future healing overhead:
    Page Heading  →  replace ID("broken-id-that-does-not-exist") with CSS("h2")
```

---

## Supported Locator Types

| Type | Selenium By |
|---|---|
| `ID` | `By.id(value)` |
| `CSS` | `By.cssSelector(value)` |
| `XPATH` | `By.xpath(value)` |
| `NAME` | `By.name(value)` |
| `LINK_TEXT` | `By.linkText(value)` |
| `PARTIAL_LINK_TEXT` | `By.partialLinkText(value)` |
| `TAG_AND_TEXT` | `By.xpath("//*[normalize-space(text())='value']")` |
| `ACCESSIBILITY_ID` | `By.cssSelector("[aria-label='value']")` |

---

## Project Structure

```
self-healing-locator/
├── src/test/java/com/example/
│   ├── locator/
│   │   ├── LocatorStrategy.java      # Single By + type + priority
│   │   └── LocatorDefinition.java    # Full fallback chain for one element
│   ├── healing/
│   │   ├── SelfHealingDriver.java    # Core engine — intercepts, walks chain, caches
│   │   ├── LocatorCache.java         # In-memory healed strategy cache
│   │   ├── HealingResult.java        # Outcome of one lookup (SUCCESS/HEALED/FAILED)
│   │   └── HealingReport.java        # Collects events, prints summary, exports HTML
│   ├── pages/
│   │   └── DemoPage.java             # POM with multi-strategy locators (incl. broken primary)
│   ├── tests/
│   │   └── SelfHealingTest.java      # 5 tests demonstrating the full healing lifecycle
│   └── utils/
│       └── BaseTest.java             # Driver setup + report generation
└── src/test/resources/
    └── testng.xml
```

---

## Running

```bash
git clone https://github.com/ademdeniz/self-healing-locator.git
cd self-healing-locator

# Run all tests (headless Chrome)
./gradlew test

# Open healing report
open healing-report.html
```

No setup needed — WebDriverManager downloads ChromeDriver automatically.

---

## What's Next

- [ ] Appium support — extend `LocatorStrategy` with `ACCESSIBILITY_ID` and `UIAUTOMATOR`
- [ ] Persistent cache across runs (serialize to JSON so healed strategies survive restarts)
- [ ] `@SelfHeal` annotation for use directly on POM `@FindBy` fields
- [ ] Integration with flaky-guard for correlated flakiness + healing data

---

## Author

**Adem Garic** — SDET / QA Engineer
4+ years in mobile and web test automation (Appium, Selenium, Jenkins, BrowserStack)
[LinkedIn](https://linkedin.com/in/adem-garic-sdet-qa) · [GitHub](https://github.com/ademdeniz)
