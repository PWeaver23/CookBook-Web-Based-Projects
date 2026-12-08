package com.cookbook;

import com.cookbook.data.RecipeRepository;
import com.cookbook.data.UserRepository;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

// Starts the whole API once to check that everything is wired together correctly.
// The MongoDB repositories are mocks and the secrets are test-only values, so this
// runs on any computer: no database and no .env file needed.
@SpringBootTest(properties = {
	"cookbook.seed-test-recipes=false",
	"cookbook.jwt-secret=test-secret-that-is-at-least-32-characters-long",
	"cookbook.admin-password=test-only-admin-password"
})
class StarterApplicationTests {

	@MockitoBean
	RecipeRepository recipes;

	@MockitoBean
	UserRepository users;

	@Test
	void contextLoads() {
	}

}
