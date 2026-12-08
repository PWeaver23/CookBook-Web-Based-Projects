# Testing

We test the CookBook app two ways:

1. **79 automated tests** that run with one command and need no database (JUnit 5, Mockito, Spring MockMvc).
2. **12 manual tests** that walk through the real website, locally and on the live site.

## 1. Automated Tests

### How to run

```bash
cd api && ./mvnw test      # Windows: mvnw.cmd test
cd ui  && ./mvnw test      # Windows: mvnw.cmd test
```

No MongoDB, no `.env` and no internet connection to recipe sites are needed: the database
repositories and page downloads are replaced with mocks, and the tests use test-only secrets.

### Latest results

| Module | Tests run | Failures | Errors | Result |
|---|---|---|---|---|
| API (`api/`) | 75 | 0 | 0 | BUILD SUCCESS |
| Website (`ui/`) | 4 | 0 | 0 | BUILD SUCCESS |
| **Total** | **79** | **0** | **0** | |

### What the tests cover

| Test class | Tests | What it checks |
|---|---|---|
| `controller/RecipeControllerTest` | 18 | List, search, get one, filter by type; creating a recipe (201 + Location, uses the logged-in user, rejects a missing title/type/ingredients/steps, unknown type or broken JSON) |
| `controller/RecipeEditDeleteTest` | 13 | Edit and delete with real security and signed tokens: the creator and admins may, other users get 403, logged-out users get 401, missing recipes get 404; editing keeps the creator and the scraped source link |
| `controller/ScraperControllerTest` | 4 | "Run scraper now": admins may run it, users get 403, logged-out users get 401, 503 when the scraper is turned off |
| `config/CorsConfigTest` | 4 | The configured website may call the API from a browser, other websites are blocked, the setting tolerates spaces and trailing slashes |
| `scraper/RecipePageParserTest` | 10 | Reads schema.org recipe data from web pages: different layouts, steps in sections, HTML cleanup, recipe type from category or title, pages without a usable recipe |
| `scraper/RecipeScraperTest` | 8 | **No duplicates**: pages already saved are skipped without downloading, running twice adds nothing, the same URL written 3 ways is saved once; failed downloads don't stop the run |
| `scraper/RecipeLinkFinderTest` | 7 | Finds recipe links on a source's listing page: same site only, matching pattern, no repeats, limit per run |
| `scraper/RecipeScrapeJobTest` | 5 | The scheduled job scrapes every source, its default schedule is once a week, it can be turned off |
| `scraper/PageFetcherTest` | 3 | Waits between page downloads (polite scraping) |
| `scraper/ScraperPropertiesTest` | 2 | Scraper settings are read from `application.properties`, with sensible defaults |
| `StarterApplicationTests` (API) | 1 | The whole API starts with all its parts wired together |
| `ApiConfigControllerTest` (website) | 3 | The website gets the API's address from the `API_BASE_URL` setting (localhost by default) |
| `StarterApplicationTests` (website) | 1 | The website app starts |

## 2. Manual Tests

Run these on the **live site** (https://cookbook-ui.onrender.com/) and/or locally (`docker compose up --build -d`, then http://localhost:8081).
Fill in **Result** (Pass / Fail), **Tester** and **Date** as you go. Any failure goes in [KNOWN_ISSUES.md](KNOWN_ISSUES.md) with a priority.

Before starting: open the site and wait for it to load (the free host may need up to a minute to wake up).

| # | Test | Steps | Expected result | Result | Tester | Date |
|---|---|---|---|---|---|---|
| M1 | Register | Click register, enter a new username and password, submit | Account is created and you can log in with it | | | |
| M2 | Log in / log out | Log in with the new account. Then log out. Then try logging in with a wrong password | Name shows after login; logout returns to logged-out view; wrong password shows an error and does not log in | | | |
| M3 | Browse and search | On the home page, look at the recipe cards. Type part of a recipe name in the search bar and press Enter | Cards show; search shows only matching recipes; clearing the search shows all again | | | |
| M4 | Filter by type | Search/filter by a type (e.g. Dessert) | Only recipes of that type show | | | |
| M5 | Random recipe | Click the random recipe button a few times | Opens a recipe page, usually a different one each time | | | |
| M6 | View recipe + shopping list | Open any recipe. Tick 2 ingredient checkboxes, then untick one | Title, ingredients and numbered steps show; ticked ingredients appear in the shopping list and disappear when unticked | | | |
| M7 | Add a recipe | Logged in, open Add Recipe, fill in name, type, 2 ingredients and 2 steps, submit. Also try submitting with the name empty | Recipe is created and appears on the home page and under My Profile, "Recipes I made"; empty name is not accepted | | | |
| M8 | Edit own recipe | Open the recipe from M7, click Edit recipe, change the title and a step, save | Page reloads with the changes. Logged in as a *different* user, the Edit/Delete buttons do not show on it | | | |
| M9 | Delete own recipe | Open the recipe from M7, click Delete recipe, confirm | Recipe is gone from the home page and My Profile | | | |
| M10 | Save a favorite | Logged in, open a recipe, click Save recipe; go to My Profile; then remove it | It appears under "Recipes I saved", and disappears after removing | | | |
| M11 | Admin runs the scraper | Log in as `admin`, go to My Profile, click **Run recipe scraper now**. When done, click it again. Open one of the new recipes | First run reports new recipes saved; second run reports **0 new** (no duplicates); scraped recipe shows "Source: openstove.org" linking to the original | | | |
| M12 | Logged-out and non-admin limits | Logged out: open My Profile, and try Add Recipe. Logged in as a normal user: open My Profile | Logged out: asked to log in, cannot add; normal user: no Admin card | | | |

## 3. Bugs Found and Fixed During Testing

| Bug | How it was found | Fix |
|---|---|---|
| The API accepted new recipes with no title, ingredients or steps, or with an unknown type (it saved them with a blank type) | Automated tests for creating recipes | Added validation (`@Valid`) and a type check to creating and editing recipes |
| `RecipeControllerTest` (18 tests) failed after login was added to the recipe endpoints | Running the full test suite | Tests updated to log in as a user and to match the new rules |
| `./mvnw` did not work (Maven wrapper settings were missing from the repo) | Following our own README on a clean setup | Added `.mvn/wrapper/maven-wrapper.properties` to `api/` and `ui/` |
| Website called `localhost:8080`, so it could not reach the API once deployed | Deploying to Render | API address and allowed website are now settings (`API_BASE_URL`, `CORS_ALLOWED_ORIGINS`) |
| Several candidate recipe sites blocked the scraper (bot checks) or did not allow scraping | Checking sites before adding them | Chose OpenStove (allows reuse, no bot check); scraper waits 1 second between pages |
