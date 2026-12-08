# Known Issues

**Priority scale**

| Priority | Meaning |
|---|---|
| P1 / P2 | Stops a core feature or workflow from working, or causes data loss or a security problem. **Must be fixed before release.** |
| P3 | Something works wrong or is missing, but there is a workaround and core features still work |
| P4 | Minor or cosmetic |

**Release status:** no open P1 or P2 issues. All 79 automated tests pass (see [TESTING.md](TESTING.md)).
Anything found during the manual test pass is added here with a priority.

## Open Issues

| # | Priority | Issue | Workaround | Plan |
|---|---|---|---|---|
| 1 | P3 | On Render's free plan the app sleeps after 15 minutes without visitors, so the **scheduled scrape only runs if the site happens to be awake** at that time. The first visit after sleeping takes up to a minute. | Admins can run the scraper any time with **Run recipe scraper now** on My Profile. Open the site a minute before a demo. | Move the API to an always-on instance (paid plan), or have an outside scheduler call the scraper. |
| 2 | P3 | If a scraped recipe is **deleted, the next scrape adds it back** while it is still listed on the source site. (Duplicates are detected by the source page address, and a deleted recipe no longer has one in the database.) | Delete it again after the source site drops it from its newest list. | Remember deleted source addresses in a small "skipped pages" list and skip them when scraping. |
| 3 | P3 | Scraped recipes show the source link but not the **full Creative Commons credit** (author and license name) that OpenStove's CC BY-NC-SA 4.0 license asks for. | The "Source" link credits the site and links to the original. | Save the author and license from the recipe data and show "Recipe by … · CC BY-NC-SA 4.0". |
| 4 | P4 | Scraped recipes are saved with creator id 0, which is also the admin account's id, so they appear under the **admin's "Recipes I made"**. | None needed; admins can edit or delete any recipe anyway. | Give the scraper its own account id. |
| 5 | P4 | OpenStove pages have no recipe category, so the type is guessed from the title and **many scraped recipes default to Dinner** (e.g. Lamingtons, a dessert). | Admins can edit a recipe and change its type. | Add more keywords to the type guesser and use the newer types (Brunch, Late Night Munchies). |
| 6 | P4 | The scraper also opens OpenStove's `/recipes/saved` page, which isn't a recipe. It is skipped, but costs one extra request per run. | None needed. | Add a list of addresses to exclude to the scraper settings. |

## Planned Configuration Change

| Change | When |
|---|---|
| The scraper runs **daily at 9:00 AM** while we test it. Switch it back to **weekly** (`cookbook.scraper.cron=0 0 3 * * MON` in `api/src/main/resources/application.properties`). | Around 2026-12-10 |

## Fixed Before Release

See "Bugs Found and Fixed During Testing" in [TESTING.md](TESTING.md).
