package com.cookbook.scraper;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.List;

// The scraper's settings, read from the "cookbook.scraper.*" lines in application.properties.
//
// A "source" is a page on a recipe site that lists recipes (for example a "newest recipes" page).
// The scraper opens that page and follows the links whose address contains linkPattern
// (for example "/recipe/"), so menus, ads and "About us" links are ignored.
@ConfigurationProperties(prefix = "cookbook.scraper")
public record ScraperProperties(List<Source> sources, int maxLinksPerSource, Duration delayBetweenPages) {

    public record Source(String listingUrl, String linkPattern) { }

    public ScraperProperties {
        // No sources configured means nothing to scrape, not an error.
        sources = sources == null ? List.of() : List.copyOf(sources);
        // Keeps each run small and polite to the sites; 0 or less means "use the default".
        if (maxLinksPerSource <= 0) {
            maxLinksPerSource = 20;
        }
        // Wait between downloads so the sites aren't flooded (many ask for 1 second in robots.txt).
        if (delayBetweenPages == null || delayBetweenPages.isNegative()) {
            delayBetweenPages = Duration.ofSeconds(1);
        }
    }
}
