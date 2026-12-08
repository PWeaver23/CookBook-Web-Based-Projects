# CookBook Web App

An online cookbook that collects recipes from around the web and lets people share their own.
Browse and search recipes by name or type, add ingredients to a shopping list, save favorites,
and post, edit and delete your own recipes. A built-in web scraper adds new recipes automatically.

## Live Site

**[https://cookbook-ui.onrender.com/](https://cookbook-ui.onrender.com/)**

Hosted on Render's free plan, which puts the site to sleep after 15 minutes without visitors.
The first visit after that can take up to a minute to load while it starts back up.

## Features (vertical slices)

| Slice | What it does |
|---|---|
| **Accounts and security** | Register, log in (JWT tokens), USER and ADMIN roles. Only a recipe's creator or an admin can edit or delete it. |
| **Recipes** | Browse, search by name, filter by type, random recipe, view a recipe, add / edit / delete your own, save favorites, build a shopping list from ingredients. |
| **Web scraper** | Finds new recipes on [OpenStove](https://openstove.org) (Creative Commons BY-NC-SA 4.0) on a schedule and saves them without duplicates. Shows a "Source" link to the original page. Admins can run it on demand from My Profile. |

Polish: redesigned UI, and the app is deployed to the web (Render + MongoDB Atlas).

## Tech Stack

| Layer | Choice |
|---|---|
| Language | Java 21 |
| Backend | Spring Boot 4 (REST API), Spring Security with JWT login tokens |
| Database | MongoDB 8 (Spring Data MongoDB); MongoDB Atlas in production |
| Frontend | HTML, CSS and plain JavaScript, served by a small Spring Boot app |
| Web scraping | jsoup, reading schema.org Recipe data (JSON-LD) |
| Build and tests | Maven (wrapper included), JUnit 5, Mockito, Spring MockMvc |
| Run and deploy | Docker and Docker Compose; Render (hosting); MongoDB Atlas (database) |

## Prerequisites

- **Docker Desktop** (includes Docker Compose): runs the whole app, including MongoDB. Nothing else is needed to run it.
- **JDK 21 or newer**: only needed to run the automated tests. Maven does not need to be installed; the included `mvnw` wrapper downloads it.
- **Git**

## Install

```bash
git clone https://github.com/PWeaver23/CookBook-Web-Based-Projects.git
cd CookBook-Web-Based-Projects
```

Copy `.env.example` to `.env` (in the project root) and fill in both values:

```bash
cp .env.example .env        # Windows PowerShell: Copy-Item .env.example .env
```

```properties
JWT_SECRET=any-text-that-is-at-least-32-characters-long
ADMIN_PASSWORD=choose-an-admin-password
```

`.env` is in `.gitignore`, so your secrets never go to GitHub.

## Run (one command)

```bash
docker compose up --build -d
```

Then open **http://localhost:8081**. Log in as `admin` with your `ADMIN_PASSWORD` to see the admin tools on My Profile.

| Address | What it is |
|---|---|
| http://localhost:8081 | The website |
| http://localhost:8080/api/recipes | The API (recipe data as JSON) |
| localhost:27017 | MongoDB |

Stop it with `docker compose down` (add `-v` to also delete the database data).
If your changes don't show up, rebuild without the cache: `docker compose build --no-cache`.

## Database Setup

Nothing to set up by hand when running locally:

- `docker compose` starts a **MongoDB 8** container (`PRO150-cookbook-mongo`). Data is kept in the `mongo-data` volume between restarts.
- On first start, the API creates the database `cookbook_db`, the **admin** account (password from `ADMIN_PASSWORD`), and a few sample recipes.

To look at the data:

```bash
docker exec -it PRO150-cookbook-mongo mongosh cookbook_db
db.recipes.find()
db.accounts.find()
```

In production the API uses **MongoDB Atlas** instead: set `MONGODB_URI` to the Atlas connection string (see below).

## Environment Variables

| Variable | Used by | Required | Default | What it is |
|---|---|---|---|---|
| `JWT_SECRET` | API | **Yes** | none | Signs login tokens (32+ characters) |
| `ADMIN_PASSWORD` | API | **Yes** | none | Password for the `admin` account created on first start |
| `MONGODB_URI` | API | No | `mongodb://localhost:27017` (Compose sets the container) | MongoDB connection string, e.g. an Atlas `mongodb+srv://...` string |
| `MONGODB_DATABASE` | API | No | `cookbook_db` | Database name |
| `CORS_ALLOWED_ORIGINS` | API | No | `http://localhost:8081` | Website address(es) allowed to call the API, comma-separated |
| `API_BASE_URL` | Website | No | `http://localhost:8080` | Where the website finds the API |
| `TZ` | Both | No | Compose sets `America/Denver` | Time zone (the scraper's schedule uses it) |

Scraper settings (sources, schedule, delay between pages) are in `api/src/main/resources/application.properties` under `cookbook.scraper.*`.

## Running the Tests

79 automated tests (JUnit 5, Mockito, MockMvc). They need **no database and no `.env`**: MongoDB and web downloads are replaced with mocks.

```bash
cd api
./mvnw test          # Windows: mvnw.cmd test
cd ../ui
./mvnw test          # Windows: mvnw.cmd test
```

Expected result: `Tests run: 75, Failures: 0` for the API and `Tests run: 4, Failures: 0` for the website.
See [docs/TESTING.md](docs/TESTING.md) for what each test class covers and the manual test plan.

## Deployment (Render + MongoDB Atlas)

1. Create a free MongoDB Atlas cluster, a database user, allow access from `0.0.0.0/0`, and copy the connection string.
2. On Render, create a **Web Service** from this repo with **Root Directory** `api`, runtime **Docker**, and the environment variables `PORT=8080`, `MONGODB_URI`, `MONGODB_DATABASE`, `JWT_SECRET`, `ADMIN_PASSWORD`, `TZ`.
3. Create a second **Web Service** with **Root Directory** `ui` and `PORT=8081`, `API_BASE_URL=<the API's Render URL>`.
4. On the API, set `CORS_ALLOWED_ORIGINS=<the website's Render URL>` (no trailing slash).

Render rebuilds both services automatically when `main` changes.

## Folder Guide

```
CookBook-Web-Based-Projects/
├── README.md                ← You are here
├── compose.yaml             ← Runs everything (includes api/ and ui/ compose files)
├── .env.example             ← Template for secrets (copy to .env)
├── docs/                    ← Testing, known issues, retrospective, diagrams
├── api/                     ← Spring Boot REST API (port 8080)
│   └── src/main/java/com/cookbook/
│       ├── config/          ← Spring Security, JWT and CORS setup
│       ├── controller/      ← REST endpoints (recipes, accounts, types, scraper)
│       ├── data/            ← MongoDB repositories and startup seeders
│       ├── dto/             ← Request and response shapes
│       ├── model/           ← Database documents (Recipe, Account, ...)
│       ├── scraper/         ← Web scraper (parser, link finder, weekly job)
│       └── services/        ← Token and id helpers
└── ui/                      ← Website (port 8081)
    └── src/main/resources/static/   ← HTML, CSS and JavaScript pages
```

## Documentation

- [Testing (automated + manual test plan)](docs/TESTING.md)
- [Known Issues](docs/KNOWN_ISSUES.md)
- [Retrospective](docs/RETROSPECTIVE.md)
- Diagrams: [technical](docs/technical_diagram.png), [database](docs/database_design.png), [wireframe](docs/webpage_wireframe.png)

## Team

| Name |
| ---- |
| Jaxon Shaw |
| Kenshin Revelo |
| Preston Weaver |
