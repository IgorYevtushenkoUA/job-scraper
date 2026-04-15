# Techstars Jobs

Scrapes [jobs.techstars.com](https://jobs.techstars.com/jobs) and exposes jobs via REST API.

## Stack

Java 21 · Spring Boot 3.3 · PostgreSQL · Redis · Flyway · OkHttp · jsoup · Playwright · Resilience4j · MapStruct · Docker

## API

```
GET  /api/v1/jobs          filters: title, company, location, tag, jobFunction, industry, isRemote
GET  /api/v1/jobs/{id}
GET  /api/v1/admin/config  runtime config (no restart needed)
POST /api/v1/admin/config

GET  /swagger-ui.html
GET  /actuator/health
```

## Scraper

Two independent scheduled jobs:

| Job | Schedule | What it does |
|---|---|---|
| **Scraper** | `scraper.schedule` | Fetches jobs list → upsert → deactivate missing |
| **Description enricher** | `scraper.description-schedule` | Fills `description IS NULL` in batches |

Source is switchable at runtime:

```bash
POST /api/v1/admin/config
{"scraper.source": "api"}        # getro.com JSON API — ~8000 jobs (default)
{"scraper.source": "playwright"}  # headless Chromium — ~800 jobs, no external API
{"scraper.source": "auto"}        # API with Playwright fallback
```

→ [INSTALL.md](INSTALL.md)
