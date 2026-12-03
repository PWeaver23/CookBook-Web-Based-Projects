package com.cookbook.scraper;

import org.jsoup.Jsoup;
import org.springframework.stereotype.Component;

import java.io.IOException;

// Downloads a web page and returns its HTML.
// Kept in its own class so the scraper tests can replace it with a fake and never go online.
//
// Every download goes through here, so this is also where the scraper stays polite:
// it waits at least delayBetweenPages (1 second by default) between one download and the next.
@Component
public class PageFetcher {

    // Tells site owners who is visiting (polite scrapers identify themselves).
    static final String USER_AGENT = "CookbookRecipeScraper/1.0 (student project)";
    static final int TIMEOUT_MS = 15_000;

    private final long delayMs;
    private long lastDownloadStartedAt = 0;

    public PageFetcher(ScraperProperties properties) {
        this.delayMs = properties.delayBetweenPages().toMillis();
    }

    public String fetch(String url) throws IOException {
        waitForTurn();
        return Jsoup.connect(url)
            .userAgent(USER_AGENT)
            .timeout(TIMEOUT_MS)
            .get()
            .html();
    }

    // Sleeps until delayMs has passed since the previous download started (no wait for the first one).
    // "synchronized" so two downloads can never start at the same moment.
    synchronized void waitForTurn() {
        long waitMs = lastDownloadStartedAt + delayMs - System.currentTimeMillis();
        if (lastDownloadStartedAt > 0 && waitMs > 0) {
            try {
                Thread.sleep(waitMs);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt(); // the app is shutting down: stop waiting
            }
        }
        lastDownloadStartedAt = System.currentTimeMillis();
    }
}
