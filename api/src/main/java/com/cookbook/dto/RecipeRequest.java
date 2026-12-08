// Represents the request body for creating or editing a recipe, with validation annotations to ensure required fields are present.
package com.cookbook.dto;

import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

// {"title": "Spaghetti", "recipeType": "Dinner", "ingredients": ["pasta", "water"], "steps": ["boil", "eat"]}
// postedById may be sent but is ignored: the API always uses the logged-in user from the token.
public record RecipeRequest(
        @NotBlank(message = "Title is required") String title,
        @NotBlank(message = "Recipe type is required") String recipeType,
        Long postedById,
        @NotEmpty(message = "At least one ingredient is required") List<String> ingredients,
        @NotEmpty(message = "At least one step is required") List<String> steps
    ) { }
