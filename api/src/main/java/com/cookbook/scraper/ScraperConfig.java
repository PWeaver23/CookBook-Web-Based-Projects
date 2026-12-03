package com.cookbook.scraper;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

// Turns on the scraper settings (ScraperProperties) so Spring fills them in from application.properties.
@Configuration
@EnableConfigurationProperties(ScraperProperties.class)
public class ScraperConfig {
}
