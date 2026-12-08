package com.cookbook.controller;

import com.cookbook.data.RecipeRepository;
import com.cookbook.data.UserRepository;
import com.cookbook.model.Account;
import com.cookbook.model.Recipe;
import com.cookbook.model.RecipeType;
import com.cookbook.dto.RecipeRequest;
import com.cookbook.dto.RecipeResponse;


import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.server.ResponseStatusException;

import jakarta.validation.Valid;

import java.net.URI;
import java.util.List;

//API endpoint for recipes, stored in the MongoDB "recipes" collection.
//Supports HTTP GET and POST requests for recipes, including searching by text, searching by id, and filtering by recipe type.
@RestController
@RequestMapping("api/recipes")
public class RecipeController {

    private final RecipeRepository recipes;
    private final UserRepository users;

    public RecipeController(RecipeRepository recipes, UserRepository users) {
        this.recipes = recipes;
        this.users = users;
    }

    // GET /api/recipes?search=... returns all recipes, or those whose title contains the search text (case-insensitive)
    // GET /api/recipes returns all recipes
    @GetMapping
    public List<Recipe> getAll(@RequestParam(required = false) String search) {
        // @RequestParam(required = false): search is null when the URL has no ?search=
        if (search == null || search.isBlank()) {
            return recipes.findAll();
        }
        return recipes.findByTitleContainingIgnoreCase(search.trim());
    }

    // GET /api/recipes/{id} returns the recipe with that id, or 404 if not found
    @GetMapping("/{id}")
    public ResponseEntity<Recipe> getOne(@PathVariable String id) {
        // @PathVariable: the {id} part of the URL. MongoDB ids look like /api/recipes/6745f1c2a9e4b83d2c1f0a7b
        return ResponseEntity.of(recipes.findById(id));   // 200 with the entry, or 404 if empty
    }

    // GET /api/recipes/category/{recipeType} returns all recipes of that type, e.g. /api/recipes/category/SNACK
    @GetMapping("/category/{recipeType}")
    public List<Recipe> getAllByCategory(@PathVariable RecipeType recipeType) {
        return recipes.findByRecipeType(recipeType);
    }

    // POST /api/recipes creates a new recipe, returning 201 Created with a Location header pointing at the new entry.
    // @Valid checks the rules in RecipeRequest (title, type, ingredients and steps are required) and answers 400 if one fails.
    @PostMapping
    public ResponseEntity<RecipeResponse> create(@Valid @RequestBody RecipeRequest body, Authentication caller) {
        Account user = users.findByUsername(caller.getName()).orElseThrow();
        Recipe recipe = new Recipe(
            body.title(),
            knownType(body.recipeType()),
            user.getId(),            // <-- from the token, not the body
            body.ingredients(),
            body.steps()
        );
        Recipe saved = recipes.save(recipe);
        return ResponseEntity.created(URI.create("/api/recipes/" + saved.getId())).body(RecipeResponse.from(saved));
    }

    // PUT /api/recipes/{id} updates a recipe. Only the recipe's creator or an admin may do this.
    @PutMapping("/{id}")
    public RecipeResponse update(@PathVariable String id, @Valid @RequestBody RecipeRequest body, Authentication caller) {
        Recipe recipe = findRecipeCallerMayChange(id, caller);
        RecipeType type = knownType(body.recipeType());

        recipe.setTitle(body.title());
        recipe.setRecipeType(type);
        recipe.setIngredients(body.ingredients());
        recipe.setSteps(body.steps());
        // postedById is NOT changed, so an admin who edits a recipe doesn't become its creator
        return RecipeResponse.from(recipes.save(recipe));
    }

    // DELETE /api/recipes/{id} deletes a recipe. Only the recipe's creator or an admin may do this.
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id, Authentication caller) {
        Recipe recipe = findRecipeCallerMayChange(id, caller);
        recipes.delete(recipe);
    }

    // "Dinner" or "DINNER" -> RecipeType.DINNER. Anything else stops the request with 400.
    private static RecipeType knownType(String text) {
        RecipeType type = RecipeType.textToType(text);
        if (type == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown recipe type " + text);
        }
        return type;
    }

    // Finds the recipe and checks that the caller may change it:
    //   ADMIN -> may change any recipe
    //   USER  -> only if the account in the token is the one that posted the recipe
    // Otherwise the request stops with 403 and the database is not touched.
    private Recipe findRecipeCallerMayChange(String id, Authentication caller) {
        Recipe recipe = recipes.findById(id).orElseThrow(() ->
            new ResponseStatusException(HttpStatus.NOT_FOUND, "No recipe with id " + id));

        boolean isAdmin = caller.getAuthorities().stream()
            .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));
        if (isAdmin) {
            return recipe;
        }

        Account user = users.findByUsername(caller.getName()).orElseThrow();
        if (!user.getId().equals(recipe.getPostedById())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only change recipes you created");
        }
        return recipe;
    }
}
