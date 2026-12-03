package com.cookbook.scraper;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests the polite delay in PageFetcher. Only waitForTurn() is called, so nothing is downloaded.
 */
class PageFetcherTest {

    private static PageFetcher fetcherWithDelay(Duration delay) {
        return new PageFetcher(new ScraperProperties(List.of(), 20, delay));
    }

    private static long millisToRun(Runnable action) {
        long start = System.nanoTime();
        action.run();
        return Duration.ofNanos(System.nanoTime() - start).toMillis();
    }

    @Test
    void firstDownloadDoesNotWait() {
        PageFetcher fetcher = fetcherWithDelay(Duration.ofMillis(300));

        assertThat(millisToRun(fetcher::waitForTurn)).isLessThan(150);
    }

    @Test
    void nextDownloadWaitsForTheDelay() {
        PageFetcher fetcher = fetcherWithDelay(Duration.ofMillis(300));
        fetcher.waitForTurn();

        assertThat(millisToRun(fetcher::waitForTurn)).isGreaterThanOrEqualTo(250);
    }

    @Test
    void zeroDelayNeverWaits() {
        PageFetcher fetcher = fetcherWithDelay(Duration.ZERO);
        fetcher.waitForTurn();

        assertThat(millisToRun(fetcher::waitForTurn)).isLessThan(150);
    }
}
