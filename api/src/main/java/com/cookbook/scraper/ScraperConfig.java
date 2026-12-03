package com.cookbook.scraper;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

// Turns on the scraper settings (ScraperProperties) so Spring fills them in from application.properties,
// and turns on @Scheduled so RecipeScrapeJob runs on its weekly schedule.
@Configuration
@EnableConfigurationProperties(ScraperProperties.class)
@EnableScheduling
public class ScraperConfig {
}
