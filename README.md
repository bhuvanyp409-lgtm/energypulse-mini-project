# EnergyPulse: Smart Meter Energy Analytics

**Mini project · Java and Spring Boot · Bhuvan P**

Household smart-meter analytics and forecasting: when a home uses power, what it costs, and how much it will use at any date and hour.

Built one piece a day, following a Java backend learning roadmap. See [docs/BUILD_PLAN.md](docs/BUILD_PLAN.md) for the plan and [docs/LOG.md](docs/LOG.md) for progress.

## Run it

Needs Java 17 or newer and Maven.

```bash
mvn spring-boot:run
```

The API runs at http://localhost:8080.

```bash
mvn test
```

## API so far

| Method | Path | What it does | Status |
|---|---|---|---|
| GET | `/api/homes` | List homes | 200 |
| POST | `/api/homes` | Add a home: `{"name": "My flat", "city": "Bengaluru"}` | 201 + `Location` |
| GET | `/api/homes/{id}` | One home | 200 / 404 |
| PUT | `/api/homes/{id}` | Change its name or city | 200 / 404 |
| DELETE | `/api/homes/{id}` | Remove it | 204 / 404 |

Errors always look like this:

```json
{ "status": 400, "message": "Some fields need fixing.", "fields": { "name": "Enter a name for this home." } }
```

## How it's built

```
controller  →  service  →  repository
(HTTP, JSON,   (rules)     (storage; in memory for now,
 validation)                PostgreSQL + JPA later)
```

- `home/HomeController`: REST endpoints; `@Valid` checks request bodies.
- `home/HomeService`: business rules; gets its repository through constructor injection.
- `home/HomeRepository`: an interface, so storage can change without touching the service.
- `home/InMemoryHomeRepository`: `ConcurrentHashMap` + `AtomicLong`, safe when requests arrive on several threads.
- `home/dto/`: request and response records, separate from the `Home` class.
- `common/GlobalExceptionHandler`: turns exceptions into consistent JSON errors.

## Tech

Java 17, Spring Boot 4.2, Maven, Bean Validation, JUnit 5, AssertJ, MockMvc.
