# Roadmap

What's done and what's next. Each item is finished when its check passes and the tests are green.

## Spring Boot API

- [x] Maven project; Homes REST API (in memory) with controller, service and repository layers, DTO records, `@Valid` and a global exception handler. *Check:* `mvn test` passes; homes can be created, listed, updated and deleted.
- [x] `MeterReading` record (timestamp, kW); `POST /api/homes/{id}/readings` (JSON list) and `GET` with `?from=&to=`. *Check:* One home's readings can't be read through another; empty and reversed date ranges are handled.
- [x] `GET /api/homes/{id}/overview`: average kW per hour, busiest and quietest hour, using streams and `Collectors.groupingBy`. *Check:* A loop version and a stream version give the same result in a test.
- [x] Overview part 2: monthly averages, weekday vs weekend, daily kWh, demand levels (median and 90th percentile). *Check:* A home with weekday-only readings returns no weekend average instead of failing.
- [x] CSV upload with `MultipartFile`; supports `Timestamp,Power_kW`, `Date;Time;Global_active_power` and watts. *Check:* A bad file returns 400 with the line number and the problem.
- [x] Home detail page in Thymeleaf with the daily pattern; logging and a `dev` profile. *Check:* The page shows a home's daily usage pattern.
- [x] Background processing for large uploads with `ExecutorService` / `CompletableFuture`; job progress endpoint. *Check:* Two concurrent uploads both finish correctly.

## PostgreSQL and JPA

- [ ] PostgreSQL schema for `homes` and `readings`; the energy report in plain SQL. *Check:* The SQL report matches the Java overview.
- [ ] `JdbcReadingRepository` with `JdbcTemplate` and batch inserts. *Check:* 50,000 readings load in a few seconds.
- [ ] Spring Data JPA entities (`Home`, `Reading`, `@OneToMany`) replace the in-memory repositories. *Check:* Data survives a restart; earlier tests still pass.
- [ ] Flyway migrations; transactional uploads; index on `(home_id, ts)` checked with `EXPLAIN ANALYZE`. *Check:* A bad row rolls back the whole upload.
- [ ] Pagination, sorting and filtering; OpenAPI docs with springdoc; N+1 query check. *Check:* Swagger UI lists every endpoint.

## Forecasting (Smile library)

- [ ] Features (hour, month, weekday, previous-hour average), 80/20 split, linear regression baseline with R², MAE, RMSE. *Check:* Scores are stored per home.
- [ ] Gradient boosting per home; `GET /api/homes/{id}/forecast?date=&hour=`. *Check:* Forecast beats the baseline on held-out data.
- [ ] Anomaly detection with Isolation Forest: `GET /api/homes/{id}/unusual`. *Check:* Unusual readings are flagged on the home page.

## Security and testing

- [ ] `User` entity; register and log in with BCrypt. *Check:* Only password hashes are stored.
- [ ] JWT authentication; USER and ADMIN roles; homes scoped to their owner. *Check:* A test shows one user can't see another user's home.
- [ ] Saved estimates and an electricity price setting (₹ per kWh). *Check:* Costs show in ₹ on the home page.
- [ ] Mockito and MockMvc security tests; Testcontainers PostgreSQL. *Check:* `mvn verify` runs against a real PostgreSQL.

## Deployment

- [ ] Multi-stage `Dockerfile`; `docker-compose.yml` with the app and PostgreSQL. *Check:* `docker compose up` runs everything from a clean checkout.
- [x] GitHub Actions build and test on every push; status badge. *Check:* A failing test fails the build.
- [ ] Architecture diagram and screenshots in the README; AWS deployment (EC2 + RDS). *Check:* The app runs from the README instructions alone.
