# EnergyPulse: Smart Meter Energy Analytics

[![Tests](https://github.com/bhuvanyp409-lgtm/energypulse-mini-project/actions/workflows/tests.yml/badge.svg?branch=main)](https://github.com/bhuvanyp409-lgtm/energypulse-mini-project/actions/workflows/tests.yml)

**Mini project · Java and Spring Boot · Bhuvan P**

EnergyPulse takes the readings from a home's smart meter and shows when it uses the most power, how that changes over the week and the year, and what counts as high demand for that home. It can also forecast a home's use for any date and hour. Costs and unusual-reading alerts are planned.

**Status:** homes, meter readings, CSV upload (large files in the background), the usage overview and a page with each home's daily pattern work. Homes and readings are kept in PostgreSQL. An upload saves completely or not at all. Lists can be paged, sorted and searched, and the API has Swagger docs. Each home can have its own model, which forecasts its use for a date and hour. Next is finding unusual readings. See the [roadmap](docs/ROADMAP.md) and [changelog](CHANGELOG.md).

## Run it

Needs Java 17 or newer, Maven, and PostgreSQL running on your computer. Create the database once; the app adds its tables on the first start:

```bash
createdb energypulse
```

```bash
mvn spring-boot:run
```

Then open http://localhost:8080. To use another database or user, set `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` and `SPRING_DATASOURCE_PASSWORD`.

For detailed logs, and page and CSS edits that show on refresh:

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

To run the tests:

```bash
mvn test
```

The tests start their own PostgreSQL, so they don't touch your data.

## Web pages

Thymeleaf and plain CSS, no JavaScript.

| Page | What it does |
|---|---|
| `/` | List your homes, search them, add one, delete one |
| `/homes/{id}` | A home's average use by hour as a chart, its busiest and quietest hour, weekdays and weekends; train its model, see the scores and get a forecast |
| `/homes/{id}/readings` | A home's readings in a table, filtered by date and sorted by time or kW; upload a CSV file or add one reading |
| `/homes/{id}/uploads/{uploadId}` | Progress and result of a large CSV upload (1 MB or more) |

## API

With the app running, http://localhost:8080/swagger-ui.html lists every endpoint and lets you try it.

| Method | Path | What it does | Status |
|---|---|---|---|
| GET | `/api/homes?search=flat` | List homes; `search` is optional and looks in names and cities | 200 / 400 |
| POST | `/api/homes` | Add a home: `{"name": "My flat", "city": "Bengaluru"}` | 201 + `Location` |
| GET | `/api/homes/{id}` | One home | 200 / 404 |
| PUT | `/api/homes/{id}` | Change its name or city | 200 / 404 |
| DELETE | `/api/homes/{id}` | Remove it and its readings | 204 / 404 |
| POST | `/api/homes/{id}/readings` | Add readings: `[{"timestamp": "2025-01-01T00:15", "kw": 0.69}]` (up to 10,000; same time again replaces the old value) | 201 / 400 / 404 |
| POST | `/api/homes/{id}/readings/csv` | Upload a CSV file (form part `file`, up to 60 MB) | 201 / 400 / 404 / 413 |
| POST | `/api/homes/{id}/uploads` | Same upload, but read in the background | 202 + `Location` / 400 / 404 / 413 / 503 |
| GET | `/api/homes/{id}/uploads/{uploadId}` | Its status (`QUEUED`, `RUNNING`, `DONE`, `FAILED`), percent read, and result or error | 200 / 404 |
| GET | `/api/homes/{id}/readings?from=2025-01-01&to=2025-01-31` | Readings, oldest first; `from` and `to` are optional whole days | 200 / 400 / 404 |
| GET | `/api/homes/{id}/overview` | Average kW by hour and by month, busiest and quietest hour, weekday vs weekend, daily kWh, demand levels | 200 / 404 |
| POST | `/api/homes/{id}/model` | Train the home's forecast model and the linear regression it's compared with, and return their scores | 200 / 404 / 409 |
| GET | `/api/homes/{id}/model` | R², MAE and RMSE from the last training; empty before the first | 200 / 404 |
| GET | `/api/homes/{id}/forecast?date=2025-02-15&hour=20` | Forecast kW for that hour and kWh for the day, with the model's average miss; 409 until the model is trained | 200 / 400 / 404 / 409 |

Both lists also take `page` (from 0), `size` (100 unless given, at most 1,000) and `sort`, such as `sort=kw,desc`. Homes sort by `id`, `name`, `city` or `createdAt`, readings by `timestamp` or `kw`. The `X-Total-Count` header has the number of matches on all pages.

Try the upload with the sample file, after adding a home:

```bash
curl -F "file=@samples/example_flat_15min.csv" http://localhost:8080/api/homes/1/readings/csv
```

The header line decides how a CSV is read: `Timestamp,Power_kW`, `Date;Time;Global_active_power`, or `Power_W` for watts. Other columns are ignored.

Errors always look like this:

```json
{ "status": 400, "message": "Some fields need fixing.", "fields": { "name": "Enter a name for this home." } }
```

## SQL report

The same numbers as the overview, worked out by PostgreSQL. `home_id` is the home's id in the app:

```bash
psql -d energypulse -v home_id=1 -f src/main/resources/db/energy-report.sql
```

## How it's built

```
browser ──► controller ──► service ──► repository
            (HTTP, pages,   (rules)     (PostgreSQL, with
             JSON, @Valid)               JPA and JDBC)
```

```
src/main/java/com/bhuvan/energypulse/
├── controller/    JSON API and web pages
├── service/       rules, averages, CSV parsing, model training
├── repository/    storage
├── model/         homes, readings, upload jobs
├── dto/           request, response and form classes
├── exception/     errors and the global handler
└── config/

src/main/resources/db/              the SQL report
src/main/resources/db/migration/    PostgreSQL tables, created by Flyway
```

## Tech

Java 17, Spring Boot 4.2, Spring MVC, Java Streams, Thymeleaf, HTML and CSS, PostgreSQL, Flyway, Spring Data JPA, Smile (machine learning), springdoc, Maven, Bean Validation, JUnit 5, AssertJ, MockMvc.

## License

[MIT](LICENSE)
