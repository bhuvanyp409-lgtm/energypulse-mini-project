# Build plan

One working feature per day, each ending with tests and a commit. Progress notes are in [LOG.md](LOG.md).

## Phase A: Spring Boot API

| Day | Feature | Done when |
|---|---|---|
| 1 ✅ | Maven project; Homes REST API (in memory) with controller, service and repository layers, DTO records, `@Valid` and a global exception handler | `mvn test` passes; homes can be created, listed, updated and deleted |
| 2 ✅ | `MeterReading` record (timestamp, kW); `POST /api/homes/{id}/readings` (JSON list) and `GET` with `?from=&to=` | One home's readings can't be read through another; empty and reversed date ranges are handled |
| 3 | `GET /api/homes/{id}/overview`: average kW per hour, busiest and quietest hour, using streams and `Collectors.groupingBy` | A loop version and a stream version give the same result in a test |
| 4 | Overview part 2: monthly averages, weekday vs weekend, daily kWh, demand levels (median and 90th percentile) | A home with weekday-only readings returns no weekend average instead of failing |
| 5 | CSV upload with `MultipartFile`; supports `Timestamp,Power_kW`, `Date;Time;Global_active_power` and watts | A bad file returns 400 with the line number and the problem |
| 6 | Home detail page in Thymeleaf with the daily pattern; logging and a `dev` profile | The page shows a home's daily usage pattern |
| 7 | Background processing for large uploads with `ExecutorService` / `CompletableFuture`; job progress endpoint | Two concurrent uploads both finish correctly |

## Phase B: PostgreSQL and JPA

| Day | Feature | Done when |
|---|---|---|
| 8 | PostgreSQL schema for `homes` and `readings`; the energy report in plain SQL | The SQL report matches the Java overview |
| 9 | `JdbcReadingRepository` with `JdbcTemplate` and batch inserts | 50,000 readings load in a few seconds |
| 10 | Spring Data JPA entities (`Home`, `Reading`, `@OneToMany`) replace the in-memory repositories | Data survives a restart; earlier tests still pass |
| 11 | Flyway migrations; transactional uploads; index on `(home_id, ts)` checked with `EXPLAIN ANALYZE` | A bad row rolls back the whole upload |
| 12 | Pagination, sorting and filtering; OpenAPI docs with springdoc; N+1 query check | Swagger UI lists every endpoint |

## Phase C: Forecasting (Smile library)

| Day | Feature | Done when |
|---|---|---|
| 13 | Features (hour, month, weekday, previous-hour average), 80/20 split, linear regression baseline with R², MAE, RMSE | Scores are stored per home |
| 14 | Gradient boosting per home; `GET /api/homes/{id}/forecast?date=&hour=` | Forecast beats the baseline on held-out data |
| 15 | Anomaly detection with Isolation Forest: `GET /api/homes/{id}/unusual` | Unusual readings are flagged on the home page |

## Phase D: Security and testing

| Day | Feature | Done when |
|---|---|---|
| 16 | `User` entity; register and log in with BCrypt | Only password hashes are stored |
| 17 | JWT authentication; USER and ADMIN roles; homes scoped to their owner | A test shows one user can't see another user's home |
| 18 | Saved estimates and an electricity price setting (₹ per kWh) | Costs show in ₹ on the home page |
| 19 | Mockito and MockMvc security tests; Testcontainers PostgreSQL | `mvn verify` runs against a real PostgreSQL |

## Phase E: Deployment

| Day | Feature | Done when |
|---|---|---|
| 20 | Multi-stage `Dockerfile`; `docker-compose.yml` with the app and PostgreSQL | `docker compose up` runs everything from a clean checkout |
| 21 | GitHub Actions build and test on every push; status badge | A failing test fails the build |
| 22 | Architecture diagram and screenshots in the README; AWS deployment (EC2 + RDS) | The app runs from the README instructions alone |

## Spring Boot 4 notes

Most tutorials still use Spring Boot 3. Differences found so far:
- The web starter is `spring-boot-starter-webmvc` (was `spring-boot-starter-web`), and its test starter is `spring-boot-starter-webmvc-test`.
- `@AutoConfigureMockMvc` is in `org.springframework.boot.webmvc.test.autoconfigure`.
- `@MockitoBean` replaces `@MockBean`.
