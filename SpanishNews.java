package webdriver_package;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.util.*;
import java.util.stream.Collectors;

public class SpanishNews {
    public static void main(String[] args) {
        // Set up WebDriver
        WebDriver driver = new ChromeDriver();
        
        driver.get("https://elpais.com/");
        System.out.println("Navigated to homePage section.\n");
        
        driver.get("https://elpais.com/opinion/");
        System.out.println("Navigated to Opinión section.\n");

        // Parse HTML with Jsoup
        String html = driver.getPageSource();
        Document doc = Jsoup.parse(html);

        // Select first 5 articles
        Elements articles = doc.select("article").stream()
                .limit(5)
                .collect(Collectors.toCollection(Elements::new));

        List<String> translatedHeaders = new ArrayList<>();
        int count = 1;

        for (Element article : articles) {
            System.out.println("\n==============================");
            System.out.println("Article " + count + ":");

            // Get title
            String title = article.select("h2, h3").text();
            System.out.println("Title (Spanish): " + title);

            // Get content
            String content = article.text();
            System.out.println("Content (Spanish): " + content);

            // Translate to English using free Google Translate endpoint
            String translatedTitle = translateToEnglish(title);
            System.out.println("Title (English): " + translatedTitle);

            translatedHeaders.add(translatedTitle);
            count++;
        }

        driver.quit();

        //Analyze repeated words in translated headers
        analyzeRepeatedWords(translatedHeaders);
    }

    // ===========================
    // Free Google Translate API 
    // ===========================
    private static String translateToEnglish(String text) {
        try {
            String url = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=es&tl=en&dt=t&q=" +
                    java.net.URLEncoder.encode(text, "UTF-8");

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

    // ===========================
    // Analyze repeated words
    // ==========================
    
    private static void analyzeRepeatedWords(List<String> translatedHeaders) {
        Map<String, Integer> wordCount = new HashMap<>();

        // Count all words (no stopword filtering)
        for (String header : translatedHeaders) {
            String[] words = header.toLowerCase().split("\\W+");
            for (String word : words) {
                if (word.isEmpty()) continue;
                wordCount.put(word, wordCount.getOrDefault(word, 0) + 1);
            }
        }

        System.out.println("\n--- Repeated Words (appearing more than twice) ---");
        boolean anyRepeated = false;
        for (Map.Entry<String, Integer> entry : wordCount.entrySet()) {
            if (entry.getValue() > 2) {
                System.out.println(entry.getKey() + " → " + entry.getValue());
                anyRepeated = true;
            }
        }

        if (!anyRepeated) {
            System.out.println("No words repeated more than twice across translated headers.");
        }

        // Optional: print all word frequencies for reference
        System.out.println("\n--- Word Frequency Debug Info ---");
        wordCount.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .forEach(e -> System.out.println(e.getKey() + " → " + e.getValue()));
    }

}
