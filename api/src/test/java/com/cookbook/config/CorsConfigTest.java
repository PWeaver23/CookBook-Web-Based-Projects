package com.cookbook.config;

import com.cookbook.controller.ScraperController;
import com.cookbook.data.UserRepository;
import com.cookbook.scraper.RecipeScrapeJob;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests that the website addresses in cookbook.cors-allowed-origins (CORS_ALLOWED_ORIGINS in the cloud)
 * may call the API from a browser, and other websites may not.
 *
 * Before a browser sends a request with a login token to another address, it first asks with an
 * OPTIONS request ("preflight"). These tests send that question the way a browser would.
 */
@WebMvcTest(controllers = ScraperController.class, properties = {
    "cookbook.jwt-secret=test-secret-that-is-at-least-32-characters-long",
    // Two sites, with stray spaces and a trailing slash, like someone might type them
    "cookbook.cors-allowed-origins= https://cookbook-ui.example.com/ , http://localhost:8081"
})
@Import({SecurityConfig.class, CorsConfigTest.TurnOnSecurity.class})
class CorsConfigTest {

    @TestConfiguration
    @EnableWebSecurity
    static class TurnOnSecurity { }

    @Autowired
    MockMvc mvc;

    @MockitoBean
    RecipeScrapeJob job;    // ScraperController needs it

    @MockitoBean
    UserRepository users;   // SecurityConfig needs it

    // What a browser on the given website sends before calling POST /api/scraper/run with a token.
    private org.springframework.test.web.servlet.ResultActions preflightFrom(String origin) throws Exception {
        return mvc.perform(options("/api/scraper/run")
            .header("Origin", origin)
            .header("Access-Control-Request-Method", "POST")
            .header("Access-Control-Request-Headers", "Authorization"));
    }

    @Test
    void theConfiguredSiteIsAllowed() throws Exception {
        preflightFrom("https://cookbook-ui.example.com")
            .andExpect(status().isOk())
            .andExpect(header().string("Access-Control-Allow-Origin", "https://cookbook-ui.example.com"));
    }

    @Test
    void everySiteInTheListIsAllowed() throws Exception {
        preflightFrom("http://localhost:8081")
            .andExpect(status().isOk())
            .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:8081"));
    }

    @Test
    void otherSitesAreBlocked() throws Exception {
        preflightFrom("https://some-other-site.example.org")
            .andExpect(status().isForbidden())
            .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }

    @Test
    void parseOriginsTrimsSpacesAndTrailingSlashes() {
        assertThat(SecurityConfig.parseOrigins(" https://a.example.com/ ,http://localhost:8081,, "))
            .containsExactly("https://a.example.com", "http://localhost:8081");
    }
}
