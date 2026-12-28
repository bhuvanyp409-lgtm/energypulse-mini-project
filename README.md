# EnergyPulse: Smart Meter Energy Analytics

[![Tests](https://github.com/bhuvanyp409-lgtm/energypulse-mini-project/actions/workflows/tests.yml/badge.svg?branch=main)](https://github.com/bhuvanyp409-lgtm/energypulse-mini-project/actions/workflows/tests.yml)

**Mini project · Java and Spring Boot · Bhuvan P**

EnergyPulse takes the readings from a home's smart meter and shows when it uses the most power, how that changes over the week and the year, and what counts as high demand for that home. Costs, forecasts and unusual-reading alerts are planned.

**Status:** homes, meter readings, CSV upload (large files in the background), the usage overview and a page with each home's daily pattern work. The PostgreSQL tables, an SQL version of the overview and a repository that saves readings in batches are ready, but the app still keeps its data in memory. Next is moving homes and readings to PostgreSQL with JPA. See the [roadmap](docs/ROADMAP.md) and [changelog](CHANGELOG.md).

## Run it

Needs Java 17 or newer and Maven.

```bash
mvn spring-boot:run
```

Then open http://localhost:8080. For detailed logs, and page and CSS edits that show on refresh:

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

To run the tests:

```bash
mvn test
```

The database tests start their own PostgreSQL, so you don't need one installed.

## Web pages

Thymeleaf and plain CSS, no JavaScript.

| Page | What it does |
|---|---|
| `/` | List your homes, add one, delete one |
| `/homes/{id}` | A home's average use by hour as a chart, its busiest and quietest hour, weekdays and weekends |
| `/homes/{id}/readings` | A home's readings in a table, filtered by date; upload a CSV file or add one reading |
| `/homes/{id}/uploads/{uploadId}` | Progress and result of a large CSV upload (1 MB or more) |

## API

| Method | Path | What it does | Status |
|---|---|---|---|
| GET | `/api/homes` | List homes | 200 |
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

The same numbers as the overview, worked out by PostgreSQL. With PostgreSQL running, load the sample file and print the report:

```bash
createdb energypulse
psql -d energypulse -f src/main/resources/db/schema.sql
psql -d energypulse -c "INSERT INTO homes (name) VALUES ('My flat')"
sed '1d;s/^/1,/' samples/example_flat_15min.csv | psql -d energypulse -c "COPY readings (home_id, ts, kw) FROM STDIN CSV"
psql -d energypulse -v home_id=1 -f src/main/resources/db/energy-report.sql
```

## How it's built

```
browser ──► controller ──► service ──► repository
            (HTTP, pages,   (rules)     (storage; in memory for now,
             JSON, @Valid)               PostgreSQL + JPA planned)
```

```
src/main/java/com/bhuvan/energypulse/
├── controller/    JSON API and web pages
├── service/       rules, averages, CSV parsing
├── repository/    storage
├── model/         Home, MeterReading
├── dto/           request, response and form classes
├── exception/     errors and the global handler
└── config/

src/main/resources/db/    PostgreSQL tables and the SQL report
```

## Tech

Java 17, Spring Boot 4.2, Spring MVC, Java Streams, Thymeleaf, HTML and CSS, PostgreSQL, Maven, Bean Validation, JUnit 5, AssertJ, MockMvc.

## License

[MIT](LICENSE)
