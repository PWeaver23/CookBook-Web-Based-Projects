package com.cookbook.scraper;

import com.cookbook.model.Recipe;
import com.cookbook.model.RecipeType;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.springframework.stereotype.Component;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

// Turns the HTML of a recipe web page into a Recipe.
//
// Most recipe sites put the recipe in the page as "schema.org Recipe" data, inside a
// <script type="application/ld+json"> tag (search engines read it to show recipe cards).
// Reading that data is far more reliable than guessing at each site's HTML layout.
//
// The parser does not download anything: it is given the HTML, so it can be tested with saved pages.
@Component
public class RecipePageParser {

    // Scraped recipes aren't posted by a user; 0 is the same "system" id the test recipes use.
    static final long SCRAPER_USER_ID = 0L;

    private final ObjectMapper json = JsonMapper.builder().build();

    // Returns the recipe on the page, or empty if the page has no usable recipe
    // (no recipe data, or it is missing a title, ingredients or steps).
    public Optional<Recipe> parse(String html, String pageUrl) {
        Document page = Jsoup.parse(html, pageUrl);
        for (Element script : page.select("script[type=application/ld+json]")) {
            JsonNode recipeNode = findRecipeNode(readJson(script.data()));
            if (recipeNode != null) {
                return toRecipe(recipeNode, pageUrl);
            }
        }
        return Optional.empty();
    }

    private JsonNode readJson(String text) {
        try {
            return json.readTree(text);
        } catch (JacksonException e) {
            return null; // broken JSON on the page: skip this script tag
        }
    }

    // The recipe can be the top-level object, one item in a list, or one item in an "@graph" list.
    private JsonNode findRecipeNode(JsonNode node) {
        if (node == null) {
            return null;
        }
        if (node.isArray()) {
            for (JsonNode item : node) {
                JsonNode found = findRecipeNode(item);
                if (found != null) {
                    return found;
                }
            }
            return null;
        }
        if (node.isObject()) {
            if (hasType(node, "Recipe")) {
                return node;
            }
            return findRecipeNode(node.get("@graph"));
        }
        return null;
    }

    // "@type" can be one string ("Recipe") or a list (["Recipe", "NewsArticle"]).
    private static boolean hasType(JsonNode node, String type) {
        JsonNode typeNode = node.path("@type");
        if (typeNode.isArray()) {
            for (JsonNode item : typeNode) {
                if (type.equals(item.asString(""))) {
                    return true;
                }
            }
            return false;
        }
        return type.equals(typeNode.asString(""));
    }

    private Optional<Recipe> toRecipe(JsonNode node, String pageUrl) {
        String title = cleanText(node.path("name").asString(""));
        List<String> ingredients = textList(node.path("recipeIngredient"));
        List<String> steps = new ArrayList<>();
        addSteps(node.path("recipeInstructions"), steps);

        if (title.isEmpty() || ingredients.isEmpty() || steps.isEmpty()) {
            return Optional.empty();
        }

        Recipe recipe = new Recipe(title, recipeType(node), SCRAPER_USER_ID, ingredients, steps);
        recipe.setSourceUrl(pageUrl);
        return Optional.of(recipe);
    }

    // A list of plain strings, e.g. "recipeIngredient": ["1 cup flour", "2 eggs"]
    private static List<String> textList(JsonNode node) {
        List<String> result = new ArrayList<>();
        if (node.isArray()) {
            for (JsonNode item : node) {
                addIfNotBlank(result, item.asString(""));
            }
        } else {
            addIfNotBlank(result, node.asString(""));
        }
        return result;
    }

    // Instructions come in several shapes, and sites mix them:
    //   "Mix and bake."                                           (one string)
    //   ["Mix.", "Bake."]                                         (list of strings)
    //   [{"@type": "HowToStep", "text": "Mix."}, ...]             (list of steps)
    //   [{"@type": "HowToSection", "itemListElement": [...]}]     (steps grouped in sections)
    private static void addSteps(JsonNode node, List<String> steps) {
        if (node.isArray()) {
            for (JsonNode item : node) {
                addSteps(item, steps);
            }
        } else if (node.isObject()) {
            if (node.has("itemListElement")) {
                addSteps(node.get("itemListElement"), steps);
            } else {
                addIfNotBlank(steps, node.path("text").asString(""));
            }
        } else {
            addIfNotBlank(steps, node.asString(""));
        }
    }

    private static void addIfNotBlank(List<String> list, String text) {
        String cleaned = cleanText(text);
        if (!cleaned.isEmpty()) {
            list.add(cleaned);
        }
    }

    // Some sites put HTML tags or entities (&amp;) inside the text: keep only the plain words.
    private static String cleanText(String text) {
        return Jsoup.parse(text).text().trim();
    }

    // Picks our RecipeType from the site's "recipeCategory", or from the title if the category doesn't say.
    // Sites use their own words ("Main Course", "Drinks", "Appetizer"), so this matches on keywords.
    // Anything that doesn't match is treated as DINNER.
    static RecipeType recipeType(JsonNode node) {
        String category = String.join(" ", textList(node.path("recipeCategory")));
        RecipeType fromCategory = typeFromWords(category);
        if (fromCategory != null) {
            return fromCategory;
        }
        RecipeType fromTitle = typeFromWords(node.path("name").asString(""));
        return fromTitle != null ? fromTitle : RecipeType.DINNER;
    }

    private static RecipeType typeFromWords(String text) {
        String words = text.toLowerCase(Locale.ROOT);
        if (containsAny(words, "breakfast", "brunch", "pancake", "waffle", "omelet")) return RecipeType.BREAKFAST;
        if (containsAny(words, "dessert", "cake", "cookie", "brownie", "baking")) return RecipeType.DESSERT;
        if (containsAny(words, "drink", "beverage", "cocktail", "smoothie")) return RecipeType.BEVERAGE;
        if (containsAny(words, "snack", "appetizer", "starter")) return RecipeType.SNACK;
        if (containsAny(words, "lunch", "sandwich", "salad", "soup")) return RecipeType.LUNCH;
        if (containsAny(words, "dinner", "main", "entree", "entrée")) return RecipeType.DINNER;
        return null;
    }

    private static boolean containsAny(String text, String... words) {
        for (String word : words) {
            if (text.contains(word)) {
                return true;
            }
        }
        return false;
    }
}
