package com.cookbook.scraper;

import com.cookbook.scraper.RecipeScraper.ScrapeResult;
import com.cookbook.scraper.ScraperProperties.Source;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

// Runs the recipe scraper once a week while the API is running.
//
// Each run: find the recipe links on every source's listing page, then let RecipeScraper
// download the new ones and save them (pages already in the database are skipped).
//
// When it runs is set by cookbook.scraper.cron (default: Mondays at 3:00 AM).
// Turn it off with cookbook.scraper.enabled=false.
@Component
@ConditionalOnProperty(name = "cookbook.scraper.enabled", havingValue = "true", matchIfMissing = true)
public class RecipeScrapeJob {

    // Spring cron format: second minute hour day-of-month month day-of-week
    static final String DEFAULT_CRON = "0 0 3 * * MON";

    private static final Logger log = LoggerFactory.getLogger(RecipeScrapeJob.class);

    private final ScraperProperties properties;
    private final RecipeLinkFinder linkFinder;
    private final RecipeScraper scraper;

    public RecipeScrapeJob(ScraperProperties properties, RecipeLinkFinder linkFinder, RecipeScraper scraper) {
        this.properties = properties;
        this.linkFinder = linkFinder;
        this.scraper = scraper;
    }

    // Also called by the admin "Run scraper now" button (ScraperController).
    // "synchronized" makes runs take turns: if the button is pressed while the scheduled run
    // is going, it waits for it to finish, so two runs can't save the same recipe twice.
    @Scheduled(cron = "${cookbook.scraper.cron:" + DEFAULT_CRON + "}")
    public synchronized ScrapeResult run() {
        log.info("Weekly recipe scrape starting ({} sources)", properties.sources().size());

        List<String> recipeLinks = new ArrayList<>();
        for (Source source : properties.sources()) {
            recipeLinks.addAll(linkFinder.findRecipeLinks(source));
        }
        return scraper.scrape(recipeLinks);
    }
}
