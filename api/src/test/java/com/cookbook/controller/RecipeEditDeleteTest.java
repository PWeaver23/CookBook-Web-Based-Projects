package com.cookbook.controller;

import com.cookbook.config.SecurityConfig;
import com.cookbook.data.RecipeRepository;
import com.cookbook.data.UserRepository;
import com.cookbook.model.Account;
import com.cookbook.model.Recipe;
import com.cookbook.model.RecipeType;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests for editing (PUT) and deleting (DELETE) recipes.
 *
 * Who may change a recipe:
 *   - a USER only if they created it (their account id == the recipe's postedById)
 *   - an ADMIN may change any recipe
 *   - anyone else gets 403 and the database is not touched
 *
 * @Import(SecurityConfig.class) turns on the real security rules, and each request carries a
 * real signed token (made with the app's own JwtEncoder), just like the website sends.
 * MongoDB is replaced by mocks, so these tests do NOT need a database running.
 */
@WebMvcTest(controllers = RecipeController.class,
            properties = "cookbook.jwt-secret=test-secret-that-is-at-least-32-characters-long")
@Import({SecurityConfig.class, RecipeEditDeleteTest.TurnOnSecurity.class})
class RecipeEditDeleteTest {

    // In Spring Boot 4, a @WebMvcTest doesn't switch Spring Security on by itself
    // (that needs the separate security test module), so this test switches it on.
    @TestConfiguration
    @EnableWebSecurity
    static class TurnOnSecurity { }

    private static final String RECIPE_ID = "6af93bea3e1938f7e77987fd";
    private static final long OWNER_ID = 5L;
    private static final long OTHER_USER_ID = 6L;

    @Autowired
    MockMvc mvc;

    @Autowired
    JwtEncoder jwtEncoder;

    @MockitoBean
    RecipeRepository recipes;

    @MockitoBean
    UserRepository users;

    private static final String EDIT_BODY = """
        {
          "title": "Better Toast",
          "recipeType": "Breakfast",
          "postedById": 999,
          "ingredients": ["2 slices of bread", "1 Tbsp of butter"],
          "steps": ["Toast the bread.", "Spread the butter.", "Eat."]
        }
        """;

    // The recipe as it is in the database before each test: made by "ada" (id 5).
    private Recipe existing;

    @BeforeEach
    void setUp() {
        existing = new Recipe("Toast", RecipeType.SNACK, OWNER_ID, List.of("1 slice of bread"), List.of("Toast it."));
        existing.setId(RECIPE_ID);
        when(recipes.findById(RECIPE_ID)).thenReturn(Optional.of(existing));
        when(recipes.findById("missing")).thenReturn(Optional.empty());
        when(recipes.save(any(Recipe.class))).thenAnswer(call -> call.getArgument(0));

        when(users.findByUsername("ada")).thenReturn(Optional.of(account(OWNER_ID, "ada", "USER")));
        when(users.findByUsername("bob")).thenReturn(Optional.of(account(OTHER_USER_ID, "bob", "USER")));
        when(users.findByUsername("admin")).thenReturn(Optional.of(account(0L, "admin", "ADMIN")));
    }

    private static Account account(long id, String username, String role) {
        return new Account(id, username, "hash", role, new HashSet<>());
    }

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

    // ---------------------------------------------------------------------
    // PUT /api/recipes/{id}  (edit a recipe)
    // ---------------------------------------------------------------------
    @Nested
    class EditRecipe {

        @Test
        void creatorCanEditTheirRecipe() throws Exception {
            mvc.perform(put("/api/recipes/" + RECIPE_ID)
                    .header("Authorization", bearer("ada", "USER"))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(EDIT_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(RECIPE_ID))
                .andExpect(jsonPath("$.title").value("Better Toast"))
                .andExpect(jsonPath("$.recipeType").value("BREAKFAST"));

            ArgumentCaptor<Recipe> saved = ArgumentCaptor.forClass(Recipe.class);
            verify(recipes).save(saved.capture());
            assertThat(saved.getValue().getId()).isEqualTo(RECIPE_ID);
            assertThat(saved.getValue().getTitle()).isEqualTo("Better Toast");
            assertThat(saved.getValue().getRecipeType()).isEqualTo(RecipeType.BREAKFAST);
            assertThat(saved.getValue().getIngredients()).containsExactly("2 slices of bread", "1 Tbsp of butter");
            assertThat(saved.getValue().getSteps()).containsExactly("Toast the bread.", "Spread the butter.", "Eat.");
        }

        @Test
        void editKeepsTheOriginalCreatorEvenIfTheBodySaysOtherwise() throws Exception {
            // EDIT_BODY sends "postedById": 999. The API must ignore it.
            mvc.perform(put("/api/recipes/" + RECIPE_ID)
                    .header("Authorization", bearer("ada", "USER"))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(EDIT_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.postedById").value(OWNER_ID));
        }

        @Test
        void editKeepsTheSourceUrlOfAScrapedRecipe() throws Exception {
            // If the edit lost sourceUrl, the weekly scraper would add the same recipe again.
            existing.setSourceUrl("https://openstove.org/recipes/toast");

            mvc.perform(put("/api/recipes/" + RECIPE_ID)
                    .header("Authorization", bearer("admin", "ADMIN"))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(EDIT_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sourceUrl").value("https://openstove.org/recipes/toast"));

            ArgumentCaptor<Recipe> saved = ArgumentCaptor.forClass(Recipe.class);
            verify(recipes).save(saved.capture());
            assertThat(saved.getValue().getSourceUrl()).isEqualTo("https://openstove.org/recipes/toast");
        }

        @Test
        void otherUserGets403AndNothingIsSaved() throws Exception {
            mvc.perform(put("/api/recipes/" + RECIPE_ID)
                    .header("Authorization", bearer("bob", "USER"))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(EDIT_BODY))
                .andExpect(status().isForbidden());

            verify(recipes, never()).save(any());
            assertThat(existing.getTitle()).isEqualTo("Toast");   // the recipe wasn't changed either
        }

        @Test
        void adminCanEditAnyonesRecipeAndDoesNotBecomeTheCreator() throws Exception {
            mvc.perform(put("/api/recipes/" + RECIPE_ID)
                    .header("Authorization", bearer("admin", "ADMIN"))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(EDIT_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Better Toast"))
                .andExpect(jsonPath("$.postedById").value(OWNER_ID));

            verify(recipes).save(any(Recipe.class));
        }

        @Test
        void returns400ForAnUnknownRecipeType() throws Exception {
            mvc.perform(put("/api/recipes/" + RECIPE_ID)
                    .header("Authorization", bearer("ada", "USER"))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                        {"title": "Pizza", "recipeType": "Pizza", "ingredients": ["dough"], "steps": ["Bake."]}
                        """))
                .andExpect(status().isBadRequest());

            verify(recipes, never()).save(any());
        }

        @Test
        void returns404WhenTheRecipeDoesNotExist() throws Exception {
            mvc.perform(put("/api/recipes/missing")
                    .header("Authorization", bearer("ada", "USER"))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(EDIT_BODY))
                .andExpect(status().isNotFound());

            verify(recipes, never()).save(any());
        }

        @Test
        void returns401WhenNotLoggedIn() throws Exception {
            mvc.perform(put("/api/recipes/" + RECIPE_ID)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(EDIT_BODY))
                .andExpect(status().isUnauthorized());

            verify(recipes, never()).save(any());
        }
    }

    // ---------------------------------------------------------------------
    // DELETE /api/recipes/{id}  (delete a recipe)
    // ---------------------------------------------------------------------
    @Nested
    class DeleteRecipe {

        @Test
        void creatorCanDeleteTheirRecipe() throws Exception {
            mvc.perform(delete("/api/recipes/" + RECIPE_ID)
                    .header("Authorization", bearer("ada", "USER")))
                .andExpect(status().isNoContent());

            verify(recipes).delete(existing);
        }

        @Test
        void otherUserGets403AndNothingIsDeleted() throws Exception {
            mvc.perform(delete("/api/recipes/" + RECIPE_ID)
                    .header("Authorization", bearer("bob", "USER")))
                .andExpect(status().isForbidden());

            verify(recipes, never()).delete(any(Recipe.class));
        }

        @Test
        void adminCanDeleteAnyonesRecipe() throws Exception {
            mvc.perform(delete("/api/recipes/" + RECIPE_ID)
                    .header("Authorization", bearer("admin", "ADMIN")))
                .andExpect(status().isNoContent());

            verify(recipes).delete(existing);
        }

        @Test
        void returns404WhenTheRecipeDoesNotExist() throws Exception {
            mvc.perform(delete("/api/recipes/missing")
                    .header("Authorization", bearer("ada", "USER")))
                .andExpect(status().isNotFound());

            verify(recipes, never()).delete(any(Recipe.class));
        }

        @Test
        void returns401WhenNotLoggedIn() throws Exception {
            mvc.perform(delete("/api/recipes/" + RECIPE_ID))
                .andExpect(status().isUnauthorized());

            verify(recipes, never()).delete(any(Recipe.class));
        }
    }
}
