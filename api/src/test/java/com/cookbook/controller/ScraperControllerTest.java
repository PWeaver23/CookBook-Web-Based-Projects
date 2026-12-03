package com.cookbook.controller;

import com.cookbook.config.SecurityConfig;
import com.cookbook.data.UserRepository;
import com.cookbook.scraper.RecipeScrapeJob;
import com.cookbook.scraper.RecipeScraper.ScrapeResult;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests for POST /api/scraper/run (the admin "Run recipe scraper now" button).
 *
 * The real security rules are on and each request carries a real signed token, like RecipeEditDeleteTest.
 * The scrape job is a mock, so nothing is downloaded and MongoDB isn't needed.
 */
@WebMvcTest(controllers = ScraperController.class,
            properties = "cookbook.jwt-secret=test-secret-that-is-at-least-32-characters-long")
@Import({SecurityConfig.class, ScraperControllerTest.TurnOnSecurity.class})
class ScraperControllerTest {

    @TestConfiguration
    @EnableWebSecurity
    static class TurnOnSecurity { }

    @Autowired
    MockMvc mvc;

    @Autowired
    JwtEncoder jwtEncoder;

    @MockitoBean
    RecipeScrapeJob job;

    @MockitoBean
    UserRepository users;   // SecurityConfig needs it

    // A signed login token for this user, like the one POST /api/auth/login hands out.
    private String bearer(String username, String role) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("cookbook")
                .subject(username)
                .issuedAt(now)
                .expiresAt(now.plusSeconds(600))
                .claim("roles", List.of(role))
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return "Bearer " + jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    @Test
    void adminRunsTheScraperAndGetsTheResult() throws Exception {
        when(job.run()).thenReturn(new ScrapeResult(3, 7, 1, 0));

        mvc.perform(post("/api/scraper/run").header("Authorization", bearer("admin", "ADMIN")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.saved").value(3))
            .andExpect(jsonPath("$.alreadySaved").value(7))
            .andExpect(jsonPath("$.noRecipe").value(1))
            .andExpect(jsonPath("$.failed").value(0));

        verify(job).run();
    }

    @Test
    void normalUserGets403AndTheScraperDoesNotRun() throws Exception {
        mvc.perform(post("/api/scraper/run").header("Authorization", bearer("ada", "USER")))
            .andExpect(status().isForbidden());

        verify(job, never()).run();
    }

    @Test
    void notLoggedInGets401AndTheScraperDoesNotRun() throws Exception {
        mvc.perform(post("/api/scraper/run"))
            .andExpect(status().isUnauthorized());

        verify(job, never()).run();
    }

    @Test
    @SuppressWarnings("unchecked")
    void scraperTurnedOffGives503() {
        // With cookbook.scraper.enabled=false there is no RecipeScrapeJob at all.
        ObjectProvider<RecipeScrapeJob> noJob = mock(ObjectProvider.class);
        ScraperController controller = new ScraperController(noJob);

        assertThatThrownBy(controller::runNow)
            .isInstanceOfSatisfying(ResponseStatusException.class,
                e -> assertThat(e.getStatusCode().value()).isEqualTo(503));
    }
}
