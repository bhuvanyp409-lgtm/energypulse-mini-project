# EnergyPulse in Java: day-by-day build plan

Each day adds one working piece, using the topic your roadmap covers at that point, and ends with a commit. The steps and resources come from your *Backend and DevOps roadmap* (Steps 2–16) and your *Java backend and placement roadmap*.

**Each day:** watch or read the resource → build the piece → run the check → write one line in `docs/LOG.md` (what you built, one bug you hit) → commit.

Your roadmap keeps **25 Dec – 31 Jan for exams**. If you build during that time, use short days and stop whenever exams need the time.

---

**Code layout and frontend rule for every day:** put each class in its layer folder (`controller/`, `service/`, `repository/`, `model/`, `dto/`, `exception/`, `config/`). Pages are Thymeleaf templates in `src/main/resources/templates/` with CSS in `static/css/`, made by Java controllers. No JavaScript.

## Phase A: First Spring Boot API (roadmap Steps 2–7)

| Day | Build | Roadmap topic | Watch / read | Done when |
|---|---|---|---|---|
| **1 ✅** | Maven project; Homes REST API (in-memory) with controller → service → repository layers, DTO records, `@Valid`, `@RestControllerAdvice`; JUnit + MockMvc tests | Step 4 Maven, JUnit · Step 6 DI, constructor injection · Step 7 first API, DTOs, validation, global errors | Amigoscode (Maven, JUnit) · Telusko (Spring DI) · Engineering Digest (first API) · [spring.io: Building a RESTful web service](https://spring.io/guides/gs/rest-service) | `mvn test` passes; create, list, update and delete a home with curl or Postman |
| **2 ✅** | `MeterReading` record (timestamp, kW); `POST /api/homes/{id}/readings` (JSON list) and `GET` with `?from=&to=` | Step 5 HTTP, status codes · Step 2 generics, `Optional` | Hussein Nasser (HTTP) · Coding with John (records, Optional) | Readings for home 1 can't be read from home 2; empty and reversed date ranges handled |
| 3 | `GET /api/homes/{id}/overview`: average kW for each hour, busiest and quietest hour, using **streams** and `Collectors.groupingBy` | Step 2 lambdas, streams, collectors | Telusko (streams) · Coding with John (lambdas) | Write it once with loops and once with streams; both give the same answer in a test |
| 4 | Overview part 2: monthly averages, weekday vs weekend, daily kWh, demand levels (median and 90th percentile) | Step 1 `Comparator`, `TreeMap` vs `HashMap` | Telusko (collections) · Defog Tech (HashMap internals) | A home with readings only on weekdays gives no weekend average instead of crashing |
| 5 | **CSV upload**: `POST /api/homes/{id}/readings/upload` with `MultipartFile`; parse `Timestamp,Power_kW`, `Date;Time;Global_active_power` and watts; custom `InvalidCsvException` | Step 2 file I/O, try-with-resources, checked vs unchecked exceptions | Coding with John (exceptions, file I/O) | Upload `samples/example_flat_15min.csv`; a bad file gets a 400 saying which line and what to fix |
| 6 | Home detail page in Thymeleaf (`templates/home.html`): the day-clock and overview built from the Java model, styled in CSS, no JavaScript; logging and `application-dev.properties` profile | Step 7 logging, profiles | Amigoscode (profiles) · spring.io "Serving Web Content with Spring MVC" | The home page at http://localhost:8080 shows a home's daily pattern, rendered by Java |
| 7 | Large uploads processed in the background with `ExecutorService` / `CompletableFuture`; `GET .../upload/{jobId}` shows progress | Step 3 threads, `synchronized`, executors | Defog Tech · Java Brains (concurrency) | Two uploads at once both finish; a test shows the race you prevented |

## Phase B: PostgreSQL + JPA (roadmap Steps 8–10)

| Day | Build | Roadmap topic | Watch / read | Done when |
|---|---|---|---|---|
| 8 | Install PostgreSQL; design tables `homes`, `readings(home_id, ts, kw)`; write the energy report in plain SQL (`GROUP BY` hour, month) | Step 8 SQL, keys, constraints, `GROUP BY` | freeCodeCamp PostgreSQL · Programming with Mosh (SQL) | Your SQL report matches the Java overview for the sample home |
| 9 | `JdbcReadingRepository` with `JdbcTemplate` and batch insert using `PreparedStatement` | Step 9 JDBC, SQL injection | Telusko · Java Brains (JDBC) | Upload 50,000 readings in a few seconds; a name with `'` in it doesn't break anything |
| 10 | Spring Data JPA: `@Entity` `Home` and `Reading`, `@OneToMany`; replace the in-memory repository | Step 10 entities, repositories, relationships | Engineering Digest · Daily Code Buffer (JPA) | Data survives a restart; Day 1 tests still pass unchanged |
| 11 | Flyway migrations; `@Transactional` upload (all rows or none); index on `(home_id, ts)` and compare `EXPLAIN ANALYZE` | Step 8 transactions, ACID, indexes | Daily Code Buffer · roadmap March notes | A failing row rolls back the whole upload; the index makes the overview query faster |
| 12 | Pagination, sorting and filtering on readings; OpenAPI docs with springdoc; check for N+1 queries | Step 10 pagination, lazy vs eager, N+1 · Swagger | Engineering Digest · Daily Code Buffer | Swagger UI at `/swagger-ui.html` lists every endpoint |

## Phase C: Machine learning in Java (Smile library)

| Day | Build | Topic | Watch / read | Done when |
|---|---|---|---|---|
| 13 | Feature builder (hour, month, day of week, weekend, previous-hour average) and an 80/20 split; Linear Regression baseline; R², MAE, RMSE | Applying streams and collections to ML data | [Smile docs](https://haifengl.github.io/) | Scores logged and stored per home |
| 14 | Gradient Boosting per home; save the model; `GET /api/homes/{id}/forecast?date=&hour=` with the 24-hour curve | Smile regression | Smile docs: regression | The honest sample-home R² is close to the Python version (about 0.32 for date and time only) |
| 15 | Isolation Forest: `GET /api/homes/{id}/unusual` (top 1% by power and hour) | Smile anomaly detection | Smile docs | Flagged readings show in the website's scatter chart |

## Phase D: Security and testing (roadmap Steps 11–12)

| Day | Build | Roadmap topic | Watch / read | Done when |
|---|---|---|---|---|
| 16 | `User` entity; register and login with **BCrypt** | Step 11 authentication, password hashing | Amigoscode · Daily Code Buffer (Spring Security) | Passwords in the database are hashes, never plain text |
| 17 | **JWT** filter chain; roles USER and ADMIN; every home query checks the owner | Step 11 JWT, role-based access | Amigoscode (JWT) | User A gets 404 for User B's home (test proves it) |
| 18 | Saved estimates and electricity price setting (₹ per kWh) | Step 10 relationships | – | The website's save button and ₹ costs work |
| 19 | Mockito service tests, MockMvc security tests, Testcontainers PostgreSQL | Step 12 testing | Amigoscode · Java Brains (testing) | `mvn verify` runs against a real PostgreSQL in Docker |

## Phase E: Ship it (roadmap Steps 13–16)

| Day | Build | Roadmap topic | Watch / read | Done when |
|---|---|---|---|---|
| 20 | Multi-stage `Dockerfile`; `docker-compose.yml` with app + PostgreSQL | Step 14 Docker | TechWorld with Nana · Abhishek Veeramalla | `docker compose up` on a clean checkout runs everything |
| 21 | GitHub Actions: build and test on every push; status badge in README | Step 15 CI/CD | TechWorld with Nana | A failing test turns the badge red |
| 22 | README with an architecture diagram, screenshots and a 5-minute demo script; optional AWS deploy (EC2 + RDS) | Step 16 AWS | Abhishek Veeramalla · Be A Better Dev | Someone else can run it from the README alone |

---

**Spring Boot 4 vs tutorials:** most videos use Spring Boot 3. The differences you'll meet:
- The web starter is `spring-boot-starter-webmvc` (it was `spring-boot-starter-web`).
- Its test starter is `spring-boot-starter-webmvc-test`.
- `@AutoConfigureMockMvc` is imported from `org.springframework.boot.webmvc.test.autoconfigure`.
- Use `@MockitoBean` instead of `@MockBean`.
