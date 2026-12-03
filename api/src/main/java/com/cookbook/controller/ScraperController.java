package com.cookbook.controller;

import com.cookbook.scraper.RecipeScrapeJob;
import com.cookbook.scraper.RecipeScraper.ScrapeResult;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

// Lets an admin run the recipe scraper right now instead of waiting for its schedule (handy for testing).
@RestController
@RequestMapping("api/scraper")
public class ScraperController {

    // ObjectProvider because the job doesn't exist when cookbook.scraper.enabled=false.
    private final ObjectProvider<RecipeScrapeJob> job;

    public ScraperController(ObjectProvider<RecipeScrapeJob> job) {
        this.job = job;
    }

    // POST /api/scraper/run  (ADMIN only) runs one scrape and returns how it went, e.g.
    //   {"saved": 3, "alreadySaved": 7, "noRecipe": 1, "failed": 0}
    // It waits for the run to finish, which takes about 1 second per page downloaded.
    @PostMapping("/run")
    @PreAuthorize("hasRole('ADMIN')")
    public ScrapeResult runNow() {
        RecipeScrapeJob scrapeJob = job.getIfAvailable();
        if (scrapeJob == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "The scraper is turned off (cookbook.scraper.enabled=false)");
        }
        return scrapeJob.run();
    }
}
