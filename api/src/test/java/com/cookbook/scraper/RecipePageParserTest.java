package com.cookbook.scraper;

import com.cookbook.model.Recipe;
import com.cookbook.model.RecipeType;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests for RecipePageParser.
 *
 * Each test builds a tiny fake web page with schema.org recipe data in it, the way real recipe
 * sites do, and checks the Recipe that comes out. Nothing is downloaded, and no Spring or MongoDB is needed.
 */
class RecipePageParserTest {

    private static final String URL = "https://example.com/recipes/pancakes";

    private final RecipePageParser parser = new RecipePageParser();

    // Wraps JSON-LD data in a minimal HTML page.
    private static String page(String jsonLd) {
        return """
            <html><head>
              <title>Some recipe site</title>
              <script type="application/ld+json">%s</script>
            </head><body><h1>Hello</h1></body></html>
            """.formatted(jsonLd);
    }

    @Test
    void readsTitleIngredientsStepsAndSourceUrl() {
        String html = page("""
            {
              "@context": "https://schema.org",
              "@type": "Recipe",
              "name": "Fluffy Pancakes",
              "recipeCategory": "Breakfast",
              "recipeIngredient": ["1 cup flour", "1 egg", "1 cup milk"],
              "recipeInstructions": [
                {"@type": "HowToStep", "text": "Whisk everything together."},
                {"@type": "HowToStep", "text": "Cook on a hot pan."}
              ]
            }
            """);

        Recipe recipe = parser.parse(html, URL).orElseThrow();

        assertThat(recipe.getTitle()).isEqualTo("Fluffy Pancakes");
        assertThat(recipe.getRecipeType()).isEqualTo(RecipeType.BREAKFAST);
        assertThat(recipe.getIngredients()).containsExactly("1 cup flour", "1 egg", "1 cup milk");
        assertThat(recipe.getSteps()).containsExactly("Whisk everything together.", "Cook on a hot pan.");
        assertThat(recipe.getSourceUrl()).isEqualTo(URL);
        assertThat(recipe.getPostedById()).isEqualTo(RecipePageParser.SCRAPER_USER_ID);
        assertThat(recipe.getId()).isNull(); // MongoDB assigns it on save
    }

    @Test
    void findsRecipeInsideGraphList() {
        // Many WordPress sites put the recipe in an "@graph" list next to other page data.
        String html = page("""
            {
              "@context": "https://schema.org",
              "@graph": [
                {"@type": "WebPage", "name": "Page"},
                {"@type": ["Recipe"], "name": "Tomato Soup",
                 "recipeIngredient": ["4 tomatoes"], "recipeInstructions": "Blend and heat."}
              ]
            }
            """);

        Recipe recipe = parser.parse(html, URL).orElseThrow();

        assertThat(recipe.getTitle()).isEqualTo("Tomato Soup");
        assertThat(recipe.getSteps()).containsExactly("Blend and heat.");
        assertThat(recipe.getRecipeType()).isEqualTo(RecipeType.LUNCH); // from "Soup" in the title
    }

    @Test
    void flattensStepsGroupedInSections() {
        String html = page("""
            {"@type": "Recipe", "name": "Layer Cake", "recipeCategory": ["Dessert"],
             "recipeIngredient": ["flour"],
             "recipeInstructions": [
               {"@type": "HowToSection", "name": "Cake", "itemListElement": [
                 {"@type": "HowToStep", "text": "Bake the layers."}]},
               {"@type": "HowToSection", "name": "Frosting", "itemListElement": [
                 {"@type": "HowToStep", "text": "Whip the frosting."},
                 {"@type": "HowToStep", "text": "Frost the cake."}]}
             ]}
            """);

        Recipe recipe = parser.parse(html, URL).orElseThrow();

        assertThat(recipe.getSteps()).containsExactly("Bake the layers.", "Whip the frosting.", "Frost the cake.");
        assertThat(recipe.getRecipeType()).isEqualTo(RecipeType.DESSERT);
    }

    @Test
    void removesHtmlTagsAndEntitiesFromText() {
        String html = page("""
            {"@type": "Recipe", "name": "Mac &amp; Cheese",
             "recipeIngredient": ["<b>2 cups</b> macaroni"],
             "recipeInstructions": ["Boil the <a href='/pasta'>pasta</a>."]}
            """);

        Recipe recipe = parser.parse(html, URL).orElseThrow();

        assertThat(recipe.getTitle()).isEqualTo("Mac & Cheese");
        assertThat(recipe.getIngredients()).containsExactly("2 cups macaroni");
        assertThat(recipe.getSteps()).containsExactly("Boil the pasta.");
    }

    @Test
    void categoryWinsOverTitleWhenChoosingType() {
        String html = page("""
            {"@type": "Recipe", "name": "Crab Cakes", "recipeCategory": "Main Course",
             "recipeIngredient": ["1 lb crab"], "recipeInstructions": ["Fry them."]}
            """);

        assertThat(parser.parse(html, URL).orElseThrow().getRecipeType()).isEqualTo(RecipeType.DINNER);
    }

    @Test
    void unknownCategoryDefaultsToDinner() {
        String html = page("""
            {"@type": "Recipe", "name": "Mystery Dish", "recipeCategory": "Other",
             "recipeIngredient": ["something"], "recipeInstructions": ["Cook it."]}
            """);

        assertThat(parser.parse(html, URL).orElseThrow().getRecipeType()).isEqualTo(RecipeType.DINNER);
    }

    @Test
    void skipsOtherScriptsAndBrokenJson() {
        String html = """
            <html><head>
              <script type="application/ld+json">{ this is not json </script>
              <script type="application/ld+json">{"@type": "Organization", "name": "Site"}</script>
              <script type="application/ld+json">
                {"@type": "Recipe", "name": "Toast", "recipeIngredient": ["bread"], "recipeInstructions": ["Toast it."]}
              </script>
            </head></html>
            """;

        assertThat(parser.parse(html, URL).map(Recipe::getTitle)).contains("Toast");
    }

    @Test
    void pageWithoutRecipeDataGivesNothing() {
        assertThat(parser.parse("<html><body><p>Just a blog post</p></body></html>", URL)).isEmpty();
    }

    @Test
    void recipeMissingIngredientsOrStepsGivesNothing() {
        String noSteps = page("""
            {"@type": "Recipe", "name": "Half a Recipe", "recipeIngredient": ["1 egg"]}
            """);
        String noIngredients = page("""
            {"@type": "Recipe", "name": "Half a Recipe", "recipeInstructions": ["Cook."]}
            """);

        assertThat(parser.parse(noSteps, URL)).isEmpty();
        assertThat(parser.parse(noIngredients, URL)).isEmpty();
    }

    @Test
    void blankEntriesAreDropped() {
        String html = page("""
            {"@type": "Recipe", "name": "Eggs",
             "recipeIngredient": ["2 eggs", "", "   "],
             "recipeInstructions": ["Scramble.", ""]}
            """);

        Optional<Recipe> recipe = parser.parse(html, URL);

        assertThat(recipe.orElseThrow().getIngredients()).isEqualTo(List.of("2 eggs"));
        assertThat(recipe.orElseThrow().getSteps()).isEqualTo(List.of("Scramble."));
    }
}
