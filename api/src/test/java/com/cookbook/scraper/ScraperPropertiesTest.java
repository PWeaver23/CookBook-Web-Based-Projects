package com.cookbook.scraper;

import com.cookbook.scraper.ScraperProperties.Source;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Checks that the "cookbook.scraper.*" lines in application.properties are read into ScraperProperties.
 *
 * ApplicationContextRunner starts a tiny Spring app with only ScraperConfig in it (no web server, no MongoDB).
 */
class ScraperPropertiesTest {

    private final ApplicationContextRunner app = new ApplicationContextRunner()
        .withUserConfiguration(ScraperConfig.class);

    @Test
    void readsSourcesFromProperties() {
        app.withPropertyValues(
                "cookbook.scraper.sources[0].listing-url=https://example.com/recipes/newest",
                "cookbook.scraper.sources[0].link-pattern=/recipe/",
                "cookbook.scraper.sources[1].listing-url=https://other.example.org/latest",
                "cookbook.scraper.sources[1].link-pattern=/recipes/",
                "cookbook.scraper.max-links-per-source=5",
                "cookbook.scraper.delay-between-pages=2s")
            .run(context -> {
                ScraperProperties properties = context.getBean(ScraperProperties.class);
                assertThat(properties.sources()).containsExactly(
                    new Source("https://example.com/recipes/newest", "/recipe/"),
                    new Source("https://other.example.org/latest", "/recipes/"));
                assertThat(properties.maxLinksPerSource()).isEqualTo(5);
                assertThat(properties.delayBetweenPages()).isEqualTo(Duration.ofSeconds(2));
            });
    }

    @Test
    void noSettingsMeansNoSourcesAndTheDefaults() {
        app.run(context -> {
            ScraperProperties properties = context.getBean(ScraperProperties.class);
            assertThat(properties.sources()).isEqualTo(List.of());
            assertThat(properties.maxLinksPerSource()).isEqualTo(20);
            assertThat(properties.delayBetweenPages()).isEqualTo(Duration.ofSeconds(1));
        });
    }
}
