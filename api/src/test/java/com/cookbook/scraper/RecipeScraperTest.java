package com.cookbook.scraper;

import com.cookbook.data.RecipeRepository;
import com.cookbook.model.Recipe;
import com.cookbook.scraper.RecipeScraper.ScrapeResult;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.io.IOException;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Tests for RecipeScraper.
 *
 * The page downloader and the database are mocks, so nothing goes online and MongoDB isn't needed.
 * The parser is the real one, so these tests also check that the pieces fit together.
 */
class RecipeScraperTest {

    private static final String PANCAKES = "https://example.com/recipes/pancakes";
    private static final String WAFFLES = "https://example.com/recipes/waffles";

    private PageFetcher fetcher;
    private RecipeRepository recipes;
    private RecipeScraper scraper;

    @BeforeEach
    void setUp() {
        fetcher = mock(PageFetcher.class);
        recipes = mock(RecipeRepository.class);
        scraper = new RecipeScraper(fetcher, new RecipePageParser(), recipes);
    }

    // A tiny recipe web page with schema.org recipe data in it.
    private static String recipePage(String title) {
        return """
            <html><head><script type="application/ld+json">
              {"@type": "Recipe", "name": "%s", "recipeCategory": "Breakfast",
               "recipeIngredient": ["1 cup flour"], "recipeInstructions": ["Cook it."]}
            </script></head></html>
            """.formatted(title);
    }

    @Test
    void savesNewRecipesWithTheirSourceUrl() throws IOException {
        when(fetcher.fetch(PANCAKES)).thenReturn(recipePage("Pancakes"));
        when(fetcher.fetch(WAFFLES)).thenReturn(recipePage("Waffles"));

        ScrapeResult result = scraper.scrape(List.of(PANCAKES, WAFFLES));

        ArgumentCaptor<Recipe> saved = ArgumentCaptor.forClass(Recipe.class);
        verify(recipes, times(2)).save(saved.capture());
        assertThat(saved.getAllValues()).extracting(Recipe::getTitle).containsExactly("Pancakes", "Waffles");
        assertThat(saved.getAllValues()).extracting(Recipe::getSourceUrl).containsExactly(PANCAKES, WAFFLES);
        assertThat(result).isEqualTo(new ScrapeResult(2, 0, 0, 0));
    }

    @Test
    void skipsPagesAlreadyInTheDatabaseWithoutDownloadingThem() throws IOException {
        when(recipes.existsBySourceUrl(PANCAKES)).thenReturn(true);
        when(fetcher.fetch(WAFFLES)).thenReturn(recipePage("Waffles"));

        ScrapeResult result = scraper.scrape(List.of(PANCAKES, WAFFLES));

        verify(fetcher, never()).fetch(PANCAKES);
        verify(recipes, times(1)).save(any());
        assertThat(result).isEqualTo(new ScrapeResult(1, 1, 0, 0));
    }

    @Test
    void runningTwiceDoesNotAddDuplicates() throws IOException {
        when(fetcher.fetch(PANCAKES)).thenReturn(recipePage("Pancakes"));

        scraper.scrape(List.of(PANCAKES));
        // After the first run, the database has the recipe from this page.
        when(recipes.existsBySourceUrl(PANCAKES)).thenReturn(true);
        ScrapeResult secondRun = scraper.scrape(List.of(PANCAKES));

        verify(recipes, times(1)).save(any());
        assertThat(secondRun).isEqualTo(new ScrapeResult(0, 1, 0, 0));
    }

    @Test
    void sameUrlTwiceInOneRunIsSavedOnce() throws IOException {
        when(fetcher.fetch(PANCAKES)).thenReturn(recipePage("Pancakes"));

        // Same page written 3 ways: plain, trailing slash, and a "#..." link to part of the page.
        ScrapeResult result = scraper.scrape(List.of(PANCAKES, PANCAKES + "/", PANCAKES + "#comments"));

        verify(fetcher, times(1)).fetch(PANCAKES);
        verify(recipes, times(1)).save(any());
        assertThat(result).isEqualTo(new ScrapeResult(1, 2, 0, 0));
    }

    @Test
    void checksTheDatabaseWithTheCleanedUpUrl() throws IOException {
        when(recipes.existsBySourceUrl(PANCAKES)).thenReturn(true);

        scraper.scrape(List.of("  " + PANCAKES + "/#step-3  "));

        verify(recipes).existsBySourceUrl(PANCAKES);
        verify(fetcher, never()).fetch(anyString());
    }

    @Test
    void pageWithoutARecipeIsCountedAndNotSaved() throws IOException {
        when(fetcher.fetch(PANCAKES)).thenReturn("<html><body>Just a blog post</body></html>");

        ScrapeResult result = scraper.scrape(List.of(PANCAKES));

        verify(recipes, never()).save(any());
        assertThat(result).isEqualTo(new ScrapeResult(0, 0, 1, 0));
    }

    @Test
    void aPageThatFailsToDownloadDoesNotStopTheRest() throws IOException {
        when(fetcher.fetch(PANCAKES)).thenThrow(new IOException("404 Not Found"));
        when(fetcher.fetch(WAFFLES)).thenReturn(recipePage("Waffles"));

        ScrapeResult result = scraper.scrape(List.of(PANCAKES, WAFFLES));

        verify(recipes, times(1)).save(any());
        assertThat(result).isEqualTo(new ScrapeResult(1, 0, 0, 1));
    }

    @Test
    void blankUrlsAreIgnored() throws IOException {
        ScrapeResult result = scraper.scrape(List.of("", "   "));

        verify(fetcher, never()).fetch(anyString());
        assertThat(result).isEqualTo(new ScrapeResult(0, 0, 0, 0));
    }
}
