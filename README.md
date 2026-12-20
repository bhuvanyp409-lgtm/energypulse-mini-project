# EnergyPulse: Smart Meter Energy Analytics

**Mini project · Java and Spring Boot · Bhuvan P**

Household smart-meter analytics and forecasting: when a home uses power, what it costs, and how much it will use at any date and hour.

Built one piece a day, following a Java backend learning roadmap. See [docs/BUILD_PLAN.md](docs/BUILD_PLAN.md) for the plan and [docs/LOG.md](docs/LOG.md) for progress.

## Run it

Needs Java 17 or newer and Maven.

```bash
mvn spring-boot:run
```

Open http://localhost:8080 for the website. The JSON API is under `/api`.

```bash
mvn test
```

## Web pages

Built in Java with Spring MVC and Thymeleaf, styled with plain CSS. There's no JavaScript: forms post to a Java controller, which renders the page again.

| Page | What it does |
|---|---|
| `/` | List your homes, add one, delete one |
| `/homes/{id}/readings` | A home's readings in a table, filtered by date; add one reading |

## API so far

| Method | Path | What it does | Status |
|---|---|---|---|
| GET | `/api/homes` | List homes | 200 |
| POST | `/api/homes` | Add a home: `{"name": "My flat", "city": "Bengaluru"}` | 201 + `Location` |
| GET | `/api/homes/{id}` | One home | 200 / 404 |
| PUT | `/api/homes/{id}` | Change its name or city | 200 / 404 |
| DELETE | `/api/homes/{id}` | Remove it and its readings | 204 / 404 |
| POST | `/api/homes/{id}/readings` | Add readings: `[{"timestamp": "2025-01-01T00:15", "kw": 0.69}]` (up to 10,000; same time again replaces the old value) | 201 / 400 / 404 |
| GET | `/api/homes/{id}/readings?from=2025-01-01&to=2025-01-31` | Readings, oldest first; `from` and `to` are optional whole days | 200 / 400 / 404 |

Errors always look like this:

```json
{ "status": 400, "message": "Some fields need fixing.", "fields": { "name": "Enter a name for this home." } }
```

## How it's built

```
browser ──► controller ──► service ──► repository
            (HTTP, pages,   (rules)     (storage; in memory for now,
             JSON, @Valid)               PostgreSQL + JPA from Day 8)
```

## Project structure

```
energypulse-java/
├── pom.xml                         Maven: dependencies and build
├── src/main/java/com/bhuvan/energypulse/
│   ├── EnergyPulseApplication.java Starts the app
│   ├── controller/                 Receives requests
│   │   ├── HomeController.java         JSON API: /api/homes
│   │   ├── HomePageController.java     Web pages: /, /homes
│   │   ├── ReadingController.java      JSON API: /api/homes/{id}/readings
│   │   └── ReadingPageController.java  Web page: /homes/{id}/readings
│   ├── service/                    Business rules
│   │   ├── HomeService.java
│   │   └── ReadingService.java         Date ranges, home must exist
│   ├── repository/                 Stores and loads data
│   │   ├── HomeRepository.java         Interface
│   │   ├── InMemoryHomeRepository.java ConcurrentHashMap + AtomicLong
│   │   ├── ReadingRepository.java      Interface
│   │   └── InMemoryReadingRepository.java  Sorted ConcurrentSkipListMap per home
│   ├── model/                      The app's own data classes
│   │   ├── Home.java
│   │   └── MeterReading.java           Record: time + kW
│   ├── dto/                        Shapes of data going in and out
│   │   ├── HomeRequest.java            JSON in
│   │   ├── HomeResponse.java           JSON out
│   │   ├── HomeForm.java               Web form in
│   │   ├── ReadingRequest.java         JSON in (one reading)
│   │   ├── ReadingResponse.java        JSON out (one reading)
│   │   ├── ReadingsAddedResponse.java  JSON out: added / replaced / total
│   │   ├── ReadingForm.java            Web form in
│   │   ├── ReadingSummary.java         What the readings page shows
│   │   └── ApiError.java               JSON error out
│   ├── exception/                  Errors and how they're reported
│   │   ├── HomeNotFoundException.java
│   │   ├── InvalidDateRangeException.java
│   │   └── GlobalExceptionHandler.java
│   └── config/                     Beans Spring should create
│       └── TimeConfig.java             The Clock
├── src/main/resources/
│   ├── application.properties      Settings
│   ├── templates/                  HTML pages (Thymeleaf)
│   │   ├── homes.html
│   │   └── readings.html
│   └── static/css/style.css        Styles
├── src/test/java/com/bhuvan/energypulse/
│   ├── controller/                 MockMvc tests for the API and pages
│   └── service/                    Plain unit tests
├── docs/
│   ├── BUILD_PLAN.md               What gets built each day
│   └── LOG.md                      What was built and learned each day
└── samples/                        Example meter data (CSV)
```

New features follow the same folders: the readings feature added `controller/ReadingController.java`, `service/ReadingService.java`, `model/MeterReading.java` and so on.

## Tech

Java 17, Spring Boot 4.2, Spring MVC, Thymeleaf, HTML and CSS, Maven, Bean Validation, JUnit 5, AssertJ, MockMvc.
