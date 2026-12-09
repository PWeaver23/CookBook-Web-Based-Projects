# Retrospective

> **DRAFT — the team fills this in.** The project facts and challenges below are taken from our repo and work history.
> The sections marked *(team)* are for each of us to write in our own words before the presentation.

## What We Built

An online cookbook that runs in the browser, stores data in MongoDB, and has user accounts with login.
Three vertical slices: **accounts and security**, **recipes** (browse, search, add, edit, delete, favorites, shopping list),
and a **web scraper** that adds recipes from OpenStove without duplicates. Polished with a redesigned UI and
deployed to the web on Render with MongoDB Atlas.

**Team:** Jaxon Shaw, Kenshin Revelo, Preston Weaver

## What We Liked *(team)*

- Jaxon: I enjoyed messing around with css and setting up the api endpoints. It was nice to see how everything worked in semi real time and be able to deal with real data.
- Kenshin: I liked adding whatever I wanted like the new recipe types especially Late night munchies even though we never really used it 
- Preston: Building the web scraper. It was cool to see real recipes from another site show up in our app automatically.
## What We Didn't Like *(team)*

- Jaxon: the button and form for users to add their own recipes took way longer than I expected it too and I ran into so many troubles with it.
- Kenshin: Setting up the user's own profile page took much longer and was a lot harder than I thought
- Preston: Deployment took much longer than expected. Our Azure subscription expired partway through, so we had to switch to Render and MongoDB Atlas.

## Team Strengths *(team)*

- small pull requests reviewed before merging to `main`
- splitting work by feature (UI redesign, search, scraper, accounts)
- a large automated test suite.

## Where We Want to Improve *(team)*

- keeping tests updated when a feature changes (the recipe tests broke when login was
added and weren't caught until release)
- keeping the README current
- planning hosting earlier.

## Challenges and How We Overcame Them

| Challenge | How we overcame it |
|---|---|
| **Hosting:** our Azure subscription expired while we were deploying, so we couldn't create anything there. | Switched to Render's free plan (runs our existing Dockerfiles straight from GitHub) and MongoDB Atlas's free database. |
| **The website only worked on our own computers:** the pages called `localhost:8080` and the API only accepted `localhost:8081`. | Made both addresses settings (`API_BASE_URL`, `CORS_ALLOWED_ORIGINS`) that default to localhost, so local development didn't change. |
| **Finding a site we were allowed to scrape:** some sites forbid scraping in their terms, and others (e.g. Foodista) block programs with a bot check. | Checked each site's terms, robots.txt and a plain download first; chose OpenStove (Creative Commons, allows it). Read standard schema.org recipe data instead of each site's layout, and wait 1 second between pages. |
| **Not adding duplicate recipes** when the scraper runs again, or when two runs overlap. | Each scraped recipe remembers its source page; the scraper checks that before downloading, cleans up URLs, and runs one at a time. Tested with automated tests. |
| **Testing the scheduled scraper** without waiting a week. | Temporarily ran it daily and added an admin-only "Run recipe scraper now" button. |
| **Tests that needed a database** or broke after adding login. | Replaced MongoDB with mocks in tests so all 79 run anywhere with one command; updated the tests to log in. |


## If We Did It Again *(team)*

- we would start out by setting up the hosted site with a branch for local development so that it would be less of a headache right before the end.
- we would spend a lot more time working on the webscraper so that we could get more data from it, even though we are pulling from an entire site it's only saving like 9 recipes at a time right now.
