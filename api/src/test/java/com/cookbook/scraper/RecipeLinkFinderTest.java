package com.cookbook.scraper;

import com.cookbook.scraper.ScraperProperties.Source;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Tests for RecipeLinkFinder.
 *
 * The page downloader is a mock that returns a fake listing page, so nothing goes online.
 */
class RecipeLinkFinderTest {

    private static final String LISTING = "https://example.com/recipes/newest";
    private static final Source SOURCE = new Source(LISTING, "/recipe/");

    private PageFetcher fetcher;

    @BeforeEach
    void setUp() {
        fetcher = mock(PageFetcher.class);
    }

    private RecipeLinkFinder finder(int maxLinksPerSource) {
        return new RecipeLinkFinder(fetcher, new ScraperProperties(List.of(SOURCE), maxLinksPerSource, null));
    }

    // A listing page with the given links on it.
    private static String listingPage(String... hrefs) {
        StringBuilder html = new StringBuilder("<html><body><nav><a href='/'>Home</a></nav><ul>");
        for (String href : hrefs) {
            html.append("<li><a href='").append(href).append("'>A recipe</a></li>");
        }
        return html.append("</ul></body></html>").toString();
    }

    @Test
    void keepsLinksMatchingThePatternAndMakesThemFullUrls() throws IOException {
        when(fetcher.fetch(LISTING)).thenReturn(listingPage(
            "/recipe/1/pancakes",
            "/about-us",
            "https://example.com/recipe/2/waffles",
            "/recipes/newest?page=2"));

        List<String> links = finder(20).findRecipeLinks(SOURCE);

        assertThat(links).containsExactly(
            "https://example.com/recipe/1/pancakes",
            "https://example.com/recipe/2/waffles");
    }

    @Test
    void ignoresLinksToOtherSites() throws IOException {
        when(fetcher.fetch(LISTING)).thenReturn(listingPage(
            "https://ads.other.com/recipe/free-stuff",
            "/recipe/1/pancakes"));

        assertThat(finder(20).findRecipeLinks(SOURCE)).containsExactly("https://example.com/recipe/1/pancakes");
    }

    @Test
    void sameRecipeLinkedTwiceIsListedOnce() throws IOException {
        // Listing pages often link a recipe from both its picture and its title.
        when(fetcher.fetch(LISTING)).thenReturn(listingPage(
            "/recipe/1/pancakes",
            "/recipe/1/pancakes/",
            "/recipe/1/pancakes#reviews"));

        assertThat(finder(20).findRecipeLinks(SOURCE)).containsExactly("https://example.com/recipe/1/pancakes");
    }

    @Test
    void stopsAtMaxLinksPerSource() throws IOException {
        when(fetcher.fetch(LISTING)).thenReturn(listingPage(
            "/recipe/1", "/recipe/2", "/recipe/3", "/recipe/4"));

        assertThat(finder(2).findRecipeLinks(SOURCE)).containsExactly(
            "https://example.com/recipe/1",
            "https://example.com/recipe/2");
    }

    @Test
    void noPatternKeepsEveryLinkOnTheSameSite() throws IOException {
        Source noPattern = new Source(LISTING, null);
        when(fetcher.fetch(LISTING)).thenReturn(listingPage("/recipe/1", "/about-us", "https://other.com/x"));

        assertThat(finder(20).findRecipeLinks(noPattern)).containsExactly(
            "https://example.com",          // the "Home" link in the menu
            "https://example.com/recipe/1",
            "https://example.com/about-us");
    }

    @Test
    void ignoresNonWebLinks() throws IOException {
        when(fetcher.fetch(LISTING)).thenReturn(listingPage(
            "mailto:chef@example.com?subject=/recipe/",
            "javascript:void('/recipe/')",
            "/recipe/1"));

        assertThat(finder(20).findRecipeLinks(SOURCE)).containsExactly("https://example.com/recipe/1");
    }

    @Test
    void listingPageThatFailsToDownloadGivesNoLinks() throws IOException {
        when(fetcher.fetch(LISTING)).thenThrow(new IOException("timed out"));

        assertThat(finder(20).findRecipeLinks(SOURCE)).isEmpty();
    }
}
