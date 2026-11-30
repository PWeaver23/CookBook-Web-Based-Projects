package com.cookbook.data;

import com.cookbook.model.Recipe;
import com.cookbook.model.RecipeType;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;

// Temporary test recipes (moved here from the old in-memory RecipeStore).
// Runs once when the API starts, and only adds them if the recipes collection is empty,
// so restarting the API never creates duplicates.
// Turn it off with cookbook.seed-test-recipes=false (the tests do this, since they run without MongoDB).
// Remove this class once real recipes can be added through the app.
@Component
@ConditionalOnProperty(name = "cookbook.seed-test-recipes", havingValue = "true", matchIfMissing = true)
public class RecipeSeeder implements ApplicationRunner {

    private final RecipeRepository recipes;

    public RecipeSeeder(RecipeRepository recipes) {
        this.recipes = recipes;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (recipes.count() > 0) {
            return;
        }
        // Steps have no "Step 1" prefix: the recipe page numbers them itself.
        recipes.saveAll(List.of(
            new Recipe("Salted Flour", RecipeType.SNACK, 0L,
                List.of("1/2 teaspoon salt", "1 cup flour"),
                List.of("Mix the salt into the flour.", "Eat the creation.")),

            new Recipe("Salted egg", RecipeType.SNACK, 0L,
                List.of("1 egg", "1 pinch of salt", "1 Tbsp of oil"),
                List.of("Heat up oil in the pan.", "Add egg and the salt.", "Flip the egg.", "Eat the egg.")),

            new Recipe("Sinigang Pork Ribs", RecipeType.DINNER, 0L,
            List.of(
                "2 lbs (900g) pork stew meat",
                "4 cups (1L) water, for cooking",
                "4 cups pork broth (saved from cooking)",
                "1-2 tomatoes",
                "1 thumb-sized piece ginger",
                "1 medium yellow onion",
                "1 large daikon radish",
                "1-2 packets Mama Sita's sinigang mix, to taste",
                "1 bunch of spinach",
                "1 bundle string beans",
                "1 tbsp salt, for initial boil",
                "Fish sauce"),
            List.of(
                "Cube the pork. Quarter the tomatoes and the onion, and dice the ginger.",
                "Slice the daikon into 1/4-inch rounds, cut the string beans into 2-inch pieces, and rinse the spinach.",
                "In a large pot, bring salted water to a boil over high heat.",
                "Add the pork and cook for 30 minutes to an hour, until the meat is tender. Remove any scum that rises to the top.",
                "Drain the cooked pork and save 4 cups of the broth.",
                "In the same pot, heat oil over medium heat. Sauté the tomatoes, ginger, and onions for 1-2 minutes until fragrant.",
                "Add the cooked pork, 4 cups of fresh water, and the daikon.",
                "Bring to a boil, then simmer for about 20-30 minutes.",
                "Stir in the sinigang mix packets to taste.",
                "Add the remaining vegetables and cook for 1-2 minutes until just tender.",
                "Remove from heat. Serve hot with steamed white rice.")),
                            new Recipe("Fluffy Pancakes", RecipeType.BREAKFAST, 0L,
                List.of(
                    "1 1/2 cups all-purpose flour",
                    "3 1/2 tsp baking powder",
                    "1 tbsp sugar",
                    "1/2 tsp salt",
                    "1 1/4 cups milk",
                    "1 egg",
                    "3 tbsp butter, melted, plus more for the pan"),
                List.of(
                    "Whisk the flour, baking powder, sugar, and salt together in a large bowl.",
                    "Make a well in the center and add the milk, egg, and melted butter. Stir until just combined. A few lumps are fine.",
                    "Heat a lightly buttered pan over medium heat.",
                    "Pour about 1/4 cup of batter per pancake. Cook for 2-3 minutes, until bubbles form on top.",
                    "Flip and cook for 1-2 minutes, until golden brown.",
                    "Serve warm with butter and syrup.")),

            new Recipe("Soft Scrambled Eggs", RecipeType.BREAKFAST, 0L,
                List.of(
                    "3 eggs",
                    "1 tbsp milk",
                    "1 tbsp butter",
                    "1/4 tsp salt",
                    "Black pepper"),
                List.of(
                    "Crack the eggs into a bowl. Add the milk, salt, and a pinch of pepper, then whisk until smooth.",
                    "Melt the butter in a nonstick pan over medium-low heat.",
                    "Pour in the eggs and let them sit for 20 seconds.",
                    "Gently push the eggs across the pan with a spatula, forming soft curds.",
                    "Remove from the heat while the eggs still look slightly wet. They will finish cooking on the plate.")),

            new Recipe("Grilled Cheese Sandwich", RecipeType.LUNCH, 0L,
                List.of(
                    "2 slices bread",
                    "2 slices cheddar cheese",
                    "1 tbsp butter, softened"),
                List.of(
                    "Spread butter on one side of each slice of bread.",
                    "Heat a pan over medium-low heat.",
                    "Place one slice butter-side down in the pan and top with the cheese.",
                    "Add the second slice on top, butter-side up.",
                    "Cook for 3-4 minutes, until golden brown. Flip and cook for another 3 minutes, until the cheese melts.",
                    "Slice in half and serve hot.")),

            new Recipe("Chicken Fried Rice", RecipeType.LUNCH, 0L,
                List.of(
                    "3 cups cooked rice, cold (day-old works best)",
                    "1 cup cooked chicken",
                    "2 eggs",
                    "1 cup frozen peas and carrots",
                    "3 green onions",
                    "2 garlic cloves",
                    "2 tbsp cooking oil",
                    "2 tbsp soy sauce",
                    "1 tsp sesame oil"),
                List.of(
                    "Dice the chicken, slice the green onions, and mince the garlic. Break up any clumps in the cold rice.",
                    "Beat the eggs in a small bowl.",
                    "Heat 1 tbsp of the cooking oil in a large pan or wok over high heat.",
                    "Pour in the eggs and scramble until just set. Move them to a plate.",
                    "Add the remaining oil, then the garlic and the peas and carrots. Stir-fry for 2 minutes.",
                    "Add the rice and chicken. Stir-fry for 3-4 minutes, pressing the rice against the pan so it gets a little crispy.",
                    "Stir in the soy sauce, sesame oil, eggs, and green onions. Cook for 1 more minute and serve.")),

            new Recipe("Chicken Adobo", RecipeType.DINNER, 0L,
                List.of(
                    "2 lbs (900g) bone-in chicken thighs",
                    "1/2 cup soy sauce",
                    "1/2 cup white vinegar",
                    "1 cup water",
                    "1 head garlic",
                    "3 bay leaves",
                    "1 tsp whole black peppercorns",
                    "1 tbsp cooking oil",
                    "1 tbsp brown sugar"),
                List.of(
                    "Peel and crush the garlic cloves.",
                    "Combine the chicken, soy sauce, vinegar, garlic, bay leaves, and peppercorns in a large pot. Let it marinate for 30 minutes.",
                    "Add the water and bring to a boil over high heat.",
                    "Reduce the heat to low, cover, and simmer for 30-35 minutes, until the chicken is tender.",
                    "Remove the chicken and set it aside. Simmer the sauce uncovered for 5-10 minutes, until it thickens slightly. Stir in the brown sugar.",
                    "Heat the oil in a pan over medium-high heat. Brown the chicken for 2-3 minutes per side.",
                    "Pour the sauce over the chicken and serve with steamed white rice.")),

            new Recipe("Spaghetti Aglio e Olio", RecipeType.DINNER, 0L,
                List.of(
                    "8 oz (225g) spaghetti",
                    "1/3 cup olive oil",
                    "6 garlic cloves",
                    "1/2 tsp red pepper flakes",
                    "1/4 cup fresh parsley",
                    "Salt",
                    "Grated parmesan, optional"),
                List.of(
                    "Thinly slice the garlic and chop the parsley.",
                    "Bring a large pot of generously salted water to a boil.",
                    "Cook the spaghetti until al dente, following the package directions. Save 1 cup of the pasta water, then drain.",
                    "While the pasta cooks, heat the olive oil in a large pan over medium-low heat. Add the garlic and cook for 2-3 minutes, until pale golden. Do not let it brown.",
                    "Add the red pepper flakes and cook for 30 seconds.",
                    "Add the spaghetti and 1/2 cup of the pasta water. Toss for 1-2 minutes, until the sauce coats the noodles. Add more water if needed.",
                    "Stir in the parsley, season with salt, and serve with parmesan if you like.")),

            new Recipe("Classic Guacamole", RecipeType.SNACK, 0L,
                List.of(
                    "3 ripe avocados",
                    "1/2 small red onion",
                    "1 jalapeño",
                    "2 tbsp fresh cilantro",
                    "2 tbsp lime juice (about 1 lime)",
                    "1/2 tsp salt"),
                List.of(
                    "Finely dice the onion. Remove the seeds from the jalapeño and mince it. Chop the cilantro.",
                    "Halve the avocados, remove the pits, and scoop the flesh into a bowl.",
                    "Mash the avocado with a fork, leaving it a little chunky.",
                    "Stir in the onion, jalapeño, cilantro, lime juice, and salt.",
                    "Taste and add more salt or lime juice if needed. Serve right away with tortilla chips.")),

            new Recipe("Chocolate Chip Cookies", RecipeType.DESSERT, 0L,
                List.of(
                    "2 1/4 cups all-purpose flour",
                    "1 tsp baking soda",
                    "1 tsp salt",
                    "1 cup (2 sticks) butter, softened",
                    "3/4 cup granulated sugar",
                    "3/4 cup brown sugar",
                    "2 eggs",
                    "2 tsp vanilla extract",
                    "2 cups chocolate chips"),
                List.of(
                    "Preheat the oven to 375°F (190°C) and line two baking sheets with parchment paper.",
                    "Whisk the flour, baking soda, and salt together in a bowl.",
                    "In a large bowl, beat the butter, granulated sugar, and brown sugar until creamy.",
                    "Beat in the eggs one at a time, then the vanilla.",
                    "Gradually stir in the flour mixture until just combined.",
                    "Fold in the chocolate chips.",
                    "Drop rounded tablespoons of dough onto the baking sheets, about 2 inches apart.",
                    "Bake for 9-11 minutes, until the edges are golden.",
                    "Let the cookies cool on the pan for 5 minutes, then move them to a rack.")),

            new Recipe("Banana Smoothie", RecipeType.BEVERAGE, 0L,
                List.of(
                    "2 ripe bananas",
                    "1 cup milk",
                    "1/2 cup plain yogurt",
                    "1 tbsp honey",
                    "1 cup ice"),
                List.of(
                    "Peel the bananas and break them into chunks.",
                    "Add the bananas, milk, yogurt, honey, and ice to a blender.",
                    "Blend on high for 30-60 seconds, until smooth.",
                    "Pour into a glass and serve right away.")),

            new Recipe("Fresh Lemonade", RecipeType.BEVERAGE, 0L,
                List.of(
                    "1 cup fresh lemon juice (about 6 lemons)",
                    "3/4 cup sugar",
                    "4 cups cold water",
                    "1 cup warm water",
                    "Ice"),
                List.of(
                    "Juice the lemons and strain out the seeds.",
                    "Stir the sugar into the warm water until it dissolves completely.",
                    "In a pitcher, combine the sugar water, lemon juice, and cold water.",
                    "Taste and add more sugar or lemon juice if needed.",
                    "Chill, then serve over ice."))
        ));
    }
}
