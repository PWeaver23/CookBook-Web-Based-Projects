package com.cookbook.scraper;

import com.cookbook.scraper.RecipeScraper.ScrapeResult;
import com.cookbook.scraper.ScraperProperties.Source;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.support.CronExpression;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Tests for RecipeScrapeJob: what one run does, that it's on a weekly schedule, and that it can be turned off.
 * The link finder and scraper are mocks, so nothing goes online and MongoDB isn't needed.
 */
class RecipeScrapeJobTest {

    private static final Source SITE_A = new Source("https://a.example.com/recipes", "/recipe/");
    private static final Source SITE_B = new Source("https://b.example.com/latest", "/recipes/");

    private final RecipeLinkFinder linkFinder = mock(RecipeLinkFinder.class);
    private final RecipeScraper scraper = mock(RecipeScraper.class);

    private RecipeScrapeJob job(Source... sources) {
        return new RecipeScrapeJob(new ScraperProperties(List.of(sources), 20, null), linkFinder, scraper);
    }

    @Test
    void scrapesTheRecipeLinksFromEverySource() {
        when(linkFinder.findRecipeLinks(SITE_A)).thenReturn(List.of("https://a.example.com/recipe/1"));
        when(linkFinder.findRecipeLinks(SITE_B)).thenReturn(List.of(
            "https://b.example.com/recipes/2", "https://b.example.com/recipes/3"));
        ScrapeResult result = new ScrapeResult(3, 0, 0, 0);
        when(scraper.scrape(List.of(
            "https://a.example.com/recipe/1", "https://b.example.com/recipes/2", "https://b.example.com/recipes/3")))
            .thenReturn(result);

        assertThat(job(SITE_A, SITE_B).run()).isEqualTo(result);
    }

    @Test
    void noSourcesMeansNothingToScrape() {
        job().run();

        verify(scraper).scrape(List.of());
    }

    @Test
    void defaultScheduleRunsOnceAWeek() throws NoSuchMethodException {
        // The @Scheduled annotation falls back to DEFAULT_CRON when cookbook.scraper.cron isn't set.
        Scheduled scheduled = RecipeScrapeJob.class.getMethod("run").getAnnotation(Scheduled.class);
        assertThat(scheduled.cron()).contains(RecipeScrapeJob.DEFAULT_CRON);

        CronExpression cron = CronExpression.parse(RecipeScrapeJob.DEFAULT_CRON);
        LocalDateTime firstRun = cron.next(LocalDateTime.of(2026, 12, 1, 0, 0));
        LocalDateTime secondRun = cron.next(firstRun);

        assertThat(firstRun).isEqualTo(LocalDateTime.of(2026, 12, 7, 3, 0)); // a Monday, 3:00 AM
        assertThat(Duration.between(firstRun, secondRun)).isEqualTo(Duration.ofDays(7));
    }

    // A tiny Spring app with just the job and mocks of what it needs (no web server, no MongoDB).
    private final ApplicationContextRunner app = new ApplicationContextRunner()
        .withUserConfiguration(ScraperConfig.class, RecipeScrapeJob.class)
        .withBean(RecipeLinkFinder.class, () -> linkFinder)
        .withBean(RecipeScraper.class, () -> scraper);

    @Test
    void jobIsOnByDefault() {
        app.run(context -> assertThat(context).hasSingleBean(RecipeScrapeJob.class));
    }

    @Test
    void jobCanBeTurnedOff() {
        app.withPropertyValues("cookbook.scraper.enabled=false")
            .run(context -> assertThat(context).doesNotHaveBean(RecipeScrapeJob.class));
    }
}
