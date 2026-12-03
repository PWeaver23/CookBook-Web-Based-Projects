package com.cookbook.scraper;

import com.cookbook.scraper.ScraperProperties.Source;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

// Finds the recipe pages linked from a source's listing page.
//
// Example: the listing page https://example.com/recipes/new links to
//   /recipe/123/pancakes   -> kept (contains the link pattern "/recipe/")
//   /about-us              -> ignored
//   https://ads.other.com  -> ignored (a different site)
@Component
public class RecipeLinkFinder {

    private static final Logger log = LoggerFactory.getLogger(RecipeLinkFinder.class);

    private final PageFetcher fetcher;
    private final ScraperProperties properties;

    public RecipeLinkFinder(PageFetcher fetcher, ScraperProperties properties) {
        this.fetcher = fetcher;
        this.properties = properties;
    }

    // The recipe links on the source's listing page, in page order (newest first on most sites),
    // without repeats, and at most maxLinksPerSource of them. Empty if the page can't be downloaded.
    public List<String> findRecipeLinks(Source source) {
        String html;
        try {
            html = fetcher.fetch(source.listingUrl());
        } catch (IOException e) {
            log.warn("Could not download listing page {}: {}", source.listingUrl(), e.getMessage());
            return List.of();
        }

        Document page = Jsoup.parse(html, source.listingUrl());
        String listingHost = host(source.listingUrl());
        String listingUrl = RecipeScraper.normalize(source.listingUrl());
        // No pattern set: keep every link on the same site (pages without a recipe are skipped later).
        String pattern = source.linkPattern() == null ? "" : source.linkPattern();
        Set<String> links = new LinkedHashSet<>();

        for (Element link : page.select("a[href]")) {
            // absUrl turns "/recipe/123" into "https://example.com/recipe/123"
            String url = RecipeScraper.normalize(link.absUrl("href"));
            boolean isRecipeLink = !url.isEmpty()
                && listingHost.equalsIgnoreCase(host(url))
                && url.contains(pattern)
                && !url.equals(listingUrl);
            if (isRecipeLink) {
                links.add(url);
            }
            if (links.size() >= properties.maxLinksPerSource()) {
                break;
            }
        }
        return new ArrayList<>(links);
    }

    private static String host(String url) {
        try {
            String host = URI.create(url).getHost();
            return host == null ? "" : host;
        } catch (IllegalArgumentException e) {
            return ""; // not a valid web address
        }
    }
}
