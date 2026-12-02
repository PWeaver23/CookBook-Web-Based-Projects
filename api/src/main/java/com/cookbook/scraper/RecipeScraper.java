package com.cookbook.scraper;

import com.cookbook.data.RecipeRepository;
import com.cookbook.model.Recipe;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

// Downloads recipe pages and saves the new recipes to the database.
//
// No duplicates: a recipe remembers the page it came from (sourceUrl). Before downloading a page,
// the scraper checks whether a recipe from that page is already saved, and skips it if so.
// It also skips a URL that shows up twice in the same run.
@Service
public class RecipeScraper {

    private static final Logger log = LoggerFactory.getLogger(RecipeScraper.class);

    private final PageFetcher fetcher;
    private final RecipePageParser parser;
    private final RecipeRepository recipes;

    public RecipeScraper(PageFetcher fetcher, RecipePageParser parser, RecipeRepository recipes) {
        this.fetcher = fetcher;
        this.parser = parser;
        this.recipes = recipes;
    }

    // How one scrape run went, e.g. "saved 3, already saved 10, no recipe 1, failed 0".
    public record ScrapeResult(int saved, int alreadySaved, int noRecipe, int failed) { }

    public ScrapeResult scrape(List<String> urls) {
        int saved = 0, alreadySaved = 0, noRecipe = 0, failed = 0;
        Set<String> seenThisRun = new HashSet<>();

        for (String rawUrl : urls) {
            String url = normalize(rawUrl);
            if (url.isEmpty()) {
                continue;
            }
            // Check before downloading, so known pages aren't downloaded again every week.
            if (!seenThisRun.add(url) || recipes.existsBySourceUrl(url)) {
                alreadySaved++;
                continue;
            }

            String html;
            try {
                html = fetcher.fetch(url);
            } catch (IOException e) {
                // One bad page (404, timeout, ...) shouldn't stop the rest of the run.
                log.warn("Could not download {}: {}", url, e.getMessage());
                failed++;
                continue;
            }

            Optional<Recipe> recipe = parser.parse(html, url);
            if (recipe.isEmpty()) {
                log.info("No recipe found on {}", url);
                noRecipe++;
                continue;
            }

            recipes.save(recipe.get());
            saved++;
        }

        ScrapeResult result = new ScrapeResult(saved, alreadySaved, noRecipe, failed);
        log.info("Recipe scrape finished: {}", result);
        return result;
    }

    // The same page can be linked as ".../pancakes", ".../pancakes/" or ".../pancakes#comments".
    // Removing the "#..." part and the trailing slash makes them one URL, so they count as one recipe.
    static String normalize(String url) {
        if (url == null) {
            return "";
        }
        String result = url.trim();
        int hash = result.indexOf('#');
        if (hash >= 0) {
            result = result.substring(0, hash);
        }
        while (result.endsWith("/")) {
            result = result.substring(0, result.length() - 1);
        }
        return result;
    }
}
