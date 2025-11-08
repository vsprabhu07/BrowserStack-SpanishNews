package webdriver_package;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.remote.RemoteWebDriver;
import org.openqa.selenium.MutableCapabilities;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.edge.EdgeOptions;
import org.openqa.selenium.firefox.FirefoxOptions;
import org.openqa.selenium.safari.SafariOptions;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.net.URL;
import java.net.URLEncoder;
import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Collectors;

public class News {

    //BrowserStack credentials
    static final String USERNAME = "vinaysprabhu_xDkrMm";
    static final String ACCESS_KEY = "MfVpLdaF3yZEuausSjdR";
    static final String HUB_URL = "https://" + USERNAME + ":" + ACCESS_KEY + "@hub-cloud.browserstack.com/wd/hub";

   
    public static void main(String[] args) throws InterruptedException {
        // 5 Parallel configurations
        String[][] browsers = {
                {"chrome", "Windows", "10"},
                {"edge", "Windows", "11"},
                {"firefox", "OS X", "Sequoia"},
                {"safari", "OS X", "Sequoia"},
                {"chrome", "android", "Google Pixel 8"}
        };

        ExecutorService executor = Executors.newFixedThreadPool(5);
        for (String[] config : browsers) {
            executor.submit(() -> {
                try {
                    runTest(config[0], config[1], config[2]);
                } catch (Exception e) {
                    e.printStackTrace();
                }
            });
        }
        executor.shutdown();
        executor.awaitTermination(15, TimeUnit.MINUTES);
    }

  //BroweserStack code 
    public static void runTest(String browser, String os, String osVersion) throws Exception {
        WebDriver driver = null;
        try {
            driver = createDriver(browser, os, osVersion);
            System.out.println("\n=== [" + browser.toUpperCase() + " on " + osVersion + "] Starting Test ===");

            // Navigate
            driver.get("https://elpais.com/");
            System.out.println("Navigated to home page.\n");

            driver.get("https://elpais.com/opinion/");
            System.out.println("Navigated to Opinión section.\n");

            // Parse HTML with Jsoup
            String html = driver.getPageSource();
            Document doc = Jsoup.parse(html);

            Elements articles = doc.select("article").stream()
                    .limit(5)
                    .collect(Collectors.toCollection(Elements::new));

            List<String> translatedHeaders = new ArrayList<>();
            int count = 1;

            for (Element article : articles) {
                System.out.println("\n==============================");
                System.out.println("Article " + count + ":");

                String title = article.select("h2, h3").text();
                System.out.println("Title (Spanish): " + title);

                String content = article.text();
                System.out.println("Content (Spanish): " + content);

                String translatedTitle = translateToEnglish(title);
                System.out.println("Title (English): " + translatedTitle);

                translatedHeaders.add(translatedTitle);
                count++;
            }

            analyzeRepeatedWords(translatedHeaders);
            markSessionStatus(driver, "passed", "All steps executed successfully");

        } catch (Exception e) {
            if (driver != null) markSessionStatus(driver, "failed", e.getMessage());
            e.printStackTrace();
        } finally {
            if (driver != null) driver.quit();
        }
    }

    //Driver for BrowserStack
    private static WebDriver createDriver(String browser, String os, String osVersion) throws Exception {
        MutableCapabilities capabilities;

        boolean isMobile = os.equalsIgnoreCase("android") || os.equalsIgnoreCase("ios");
        if (isMobile) {
            capabilities = new MutableCapabilities();
            Map<String, Object> bstackOptions = new HashMap<>();
            bstackOptions.put("deviceName", osVersion);
            bstackOptions.put("realMobile", "true");
            bstackOptions.put("projectName", "ElPais Scraper");
            bstackOptions.put("buildName", "ElPais Translation Build #1");
            bstackOptions.put("sessionName", "Mobile Test - " + osVersion);
            capabilities.setCapability("bstack:options", bstackOptions);
        } else {
            switch (browser.toLowerCase()) {
                case "chrome" -> capabilities = new ChromeOptions();
                case "firefox" -> capabilities = new FirefoxOptions();
                case "edge" -> capabilities = new EdgeOptions();
                case "safari" -> capabilities = new SafariOptions();
                default -> capabilities = new ChromeOptions();
            }

            Map<String, Object> bstackOptions = new HashMap<>();
            bstackOptions.put("os", os);
            bstackOptions.put("osVersion", osVersion);
            bstackOptions.put("projectName", "ElPais Scraper");
            bstackOptions.put("buildName", "ElPais Translation Build #1");
            bstackOptions.put("sessionName", "Desktop Test - " + browser + " on " + osVersion);
            capabilities.setCapability("bstack:options", bstackOptions);
        }

        RemoteWebDriver driver = new RemoteWebDriver(new URL(HUB_URL), capabilities);
        System.out.println(" BrowserStack Session URL: https://automate.browserstack.com/sessions/" + driver.getSessionId());
        return driver;
    }

    //Google Translate API
    private static String translateToEnglish(String text) {
        try {
            String url = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=es&tl=en&dt=t&q=" +
                    URLEncoder.encode(text, "UTF-8");

            java.net.URLConnection connection = new java.net.URL(url).openConnection();
            java.io.InputStream response = connection.getInputStream();
            java.util.Scanner scanner = new java.util.Scanner(response);
            String responseBody = scanner.useDelimiter("\\A").next();
            scanner.close();

            return responseBody.split("\"")[1];
        } catch (Exception e) {
            return "[Translation failed: " + e.getMessage() + "]";
        }
    }

    //repeated words
    private static void analyzeRepeatedWords(List<String> translatedHeaders) {
        Map<String, Integer> wordCount = new HashMap<>();
        for (String header : translatedHeaders) {
            String[] words = header.toLowerCase().split("\\W+");
            for (String word : words) {
                if (word.isEmpty()) continue;
                wordCount.put(word, wordCount.getOrDefault(word, 0) + 1);
            }
        }

        System.out.println("\n--- Repeated Words (appearing >2 times) ---");
        boolean any = false;
        for (Map.Entry<String, Integer> e : wordCount.entrySet()) {
            if (e.getValue() > 2) {
                System.out.println(e.getKey() + " → " + e.getValue());
                any = true;
            }
        }
        if (!any) System.out.println("No words repeated more than twice.");
    }

    // BrowserStack Session Result
    private static void markSessionStatus(WebDriver driver, String status, String reason) {
        ((RemoteWebDriver) driver).executeScript(
                "browserstack_executor: {\"action\": \"setSessionStatus\", \"arguments\": {\"status\":\"" + status + "\", \"reason\": \"" + reason + "\"}}"
        );
    }
}
