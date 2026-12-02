package com.cookbook.scraper;

import org.jsoup.Jsoup;
import org.springframework.stereotype.Component;

import java.io.IOException;

// Downloads a web page and returns its HTML.
// Kept in its own class so the scraper tests can replace it with a fake and never go online.
@Component
public class PageFetcher {

    // Tells site owners who is visiting (polite scrapers identify themselves).
    static final String USER_AGENT = "CookbookRecipeScraper/1.0 (student project)";
    static final int TIMEOUT_MS = 15_000;

    public String fetch(String url) throws IOException {
        return Jsoup.connect(url)
            .userAgent(USER_AGENT)
            .timeout(TIMEOUT_MS)
            .get()
            .html();
    }
}
