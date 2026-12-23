# EnergyPulse: Smart Meter Energy Analytics

[![Tests](https://github.com/bhuvanyp409-lgtm/energypulse-mini-project/actions/workflows/tests.yml/badge.svg?branch=main)](https://github.com/bhuvanyp409-lgtm/energypulse-mini-project/actions/workflows/tests.yml)

**Mini project · Java and Spring Boot · Bhuvan P**

A smart meter records how much power a home is using every few minutes, but the raw numbers don't tell you much. EnergyPulse turns them into answers: when a home uses the most power, how that changes across the week and the year, what it costs, and how much it is likely to use at a given date and hour.

You add your homes, load their meter readings, and the app works out the patterns. Later it will forecast usage and flag readings that look unusual.

**Status:** homes, meter readings, CSV upload and the full usage overview (hours, months, weekday vs weekend, daily kWh, demand levels) work; homes and readings also have web pages. Next up is a page for each home showing its daily pattern. See the [roadmap](docs/ROADMAP.md) for what's planned and the [changelog](CHANGELOG.md) for what's changed.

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
| `/homes/{id}/readings` | A home's readings in a table, filtered by date; upload a CSV file or add one reading |

## API so far

| Method | Path | What it does | Status |
|---|---|---|---|
| GET | `/api/homes` | List homes | 200 |
| POST | `/api/homes` | Add a home: `{"name": "My flat", "city": "Bengaluru"}` | 201 + `Location` |
| GET | `/api/homes/{id}` | One home | 200 / 404 |
| PUT | `/api/homes/{id}` | Change its name or city | 200 / 404 |
| DELETE | `/api/homes/{id}` | Remove it and its readings | 204 / 404 |
| POST | `/api/homes/{id}/readings` | Add readings: `[{"timestamp": "2025-01-01T00:15", "kw": 0.69}]` (up to 10,000; same time again replaces the old value) | 201 / 400 / 404 |
| POST | `/api/homes/{id}/readings/csv` | Upload a CSV file (form part `file`, up to 60 MB) | 201 / 400 / 404 / 413 |
| GET | `/api/homes/{id}/readings?from=2025-01-01&to=2025-01-31` | Readings, oldest first; `from` and `to` are optional whole days | 200 / 400 / 404 |
| GET | `/api/homes/{id}/overview` | Average kW by hour and by month, busiest and quietest hour, weekday vs weekend, daily kWh, demand levels | 200 / 404 |

Try the upload with the sample file, after adding a home:

```bash
curl -F "file=@samples/example_flat_15min.csv" http://localhost:8080/api/homes/1/readings/csv
```

The header line decides how a CSV is read: `Timestamp,Power_kW`, `Date;Time;Global_active_power`, or `Power_W` for watts. Other columns are ignored.

Errors always look like this:

```json
{ "status": 400, "message": "Some fields need fixing.", "fields": { "name": "Enter a name for this home." } }
```

## How it's built

```
browser ──► controller ──► service ──► repository
            (HTTP, pages,   (rules)     (storage; in memory for now,
             JSON, @Valid)               PostgreSQL + JPA planned)
```

## Project structure

```
energypulse-mini-project/
├── pom.xml                         Maven: dependencies and build
├── src/main/java/com/bhuvan/energypulse/
│   ├── EnergyPulseApplication.java Starts the app
│   ├── controller/                 Receives requests
│   │   ├── HomeController.java         JSON API: /api/homes
│   │   ├── HomePageController.java     Web pages: /, /homes
│   │   ├── OverviewController.java     JSON API: /api/homes/{id}/overview
│   │   ├── ReadingController.java      JSON API: /api/homes/{id}/readings
│   │   └── ReadingPageController.java  Web page: /homes/{id}/readings
│   ├── service/                    Business rules
│   │   ├── CsvReadingParser.java       CSV text to readings, line numbers in errors
│   │   ├── CsvUploadService.java       Saves a file only if all of it is valid
│   │   ├── HomeService.java
│   │   ├── OverviewService.java        Averages with streams + groupingBy, percentiles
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
│   │   ├── CsvUploadResponse.java      JSON out: added / replaced / skipped / total
│   │   ├── ParsedCsv.java              What the CSV parser found
│   │   ├── ReadingForm.java            Web form in
│   │   ├── ReadingSummary.java         What the readings page shows
│   │   ├── OverviewResponse.java       JSON out: the usage overview
│   │   ├── HourlyAverage.java          One hour of the day and its average kW
│   │   ├── MonthlyAverage.java         One month and its average kW
│   │   ├── DemandLevels.java           Where low and high demand start
│   │   └── ApiError.java               JSON error out
│   ├── exception/                  Errors and how they're reported
│   │   ├── HomeNotFoundException.java
│   │   ├── InvalidDateRangeException.java
│   │   ├── CsvFormatException.java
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
│   ├── ROADMAP.md                  What's done and what's next
│   └── spring-boot-4-notes.md      Differences from Spring Boot 3 tutorials
├── .github/workflows/tests.yml     Runs the tests on every push
├── CHANGELOG.md                    What changed, newest first
├── LICENSE                         MIT
└── samples/                        Example meter data (CSV)
```

New features follow the same folders: the readings feature added `controller/ReadingController.java`, `service/ReadingService.java`, `model/MeterReading.java` and so on.

## Tech

Java 17, Spring Boot 4.2, Spring MVC, Java Streams, Thymeleaf, HTML and CSS, Maven, Bean Validation, JUnit 5, AssertJ, MockMvc.

## License

[MIT](LICENSE)
