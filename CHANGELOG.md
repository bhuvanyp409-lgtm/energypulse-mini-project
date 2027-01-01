# Changelog

Newest first.

## Forecasts

**Added**
- `GET /api/homes/{id}/forecast?date=&hour=` forecasts the kW for that hour and the kWh for the day. The home page has a form for it.
- Training now also makes a gradient boosting model from the hour, month and weekday. It's saved with the home and makes the forecasts.
- Both models are scored on the same readings. On the sample file, R² is 0.67 for gradient boosting and 0.40 for linear regression.
- Homes trained in an earlier version need training again before they can forecast.

## Linear regression scores

**Added**
- `POST /api/homes/{id}/model` trains a model on the home's readings, and `GET` shows its scores. The home page has a button for it.
- The model predicts kW from the hour, month, weekday and the average of the hour before.
- R², MAE and RMSE come from the 20% of readings it wasn't trained on, and are stored for each home.
- Training needs at least 200 readings that have another reading in the hour before them.

## Pages, sorting, search and API docs

**Added**
- `GET /api/homes` and `GET /api/homes/{id}/readings` take `page`, `size` and `sort`. They now return 100 rows unless you ask for more (up to 1,000), with the full count in `X-Total-Count`.
- Search homes by name or city, in the API and on the homes page.
- The readings page shows every reading, 200 at a time, and sorts by time or kW.
- API docs you can try out at `/swagger-ui.html`.

## Flyway and all-or-nothing uploads

**Added**
- Flyway creates and updates the tables when the app starts. A database from an earlier version keeps its data.
- Deleting a home waits for readings that are being saved to it.

**Fixed**
- A value the database refuses no longer leaves part of the upload saved.

## Homes and readings kept in PostgreSQL

**Added**
- Homes and readings are still there after a restart. Upload progress is still lost.
- The app now needs a PostgreSQL database called `energypulse`. It creates its tables on the first start.

**Fixed**
- A reading for a home that is deleted during an upload gives a 404 instead of being kept.

## Readings in PostgreSQL

**Added**
- `JdbcReadingRepository` saves and reads readings in PostgreSQL, 1,000 rows at a time. The app doesn't use it yet.
- Tests on a real PostgreSQL, including 50,000 readings and two uploads at once.

## PostgreSQL tables and SQL report

**Added**
- `schema.sql` with tables for homes and readings. The app doesn't use them yet.
- `energy-report.sql` gives the same numbers as the overview for one home. The README shows how to run it.
- Tests that start their own PostgreSQL and compare the report with the overview.

## Background uploads

**Added**
- `POST /api/homes/{id}/uploads` takes a CSV and answers straight away. `GET /api/homes/{id}/uploads/{uploadId}` shows its progress and result.
- Files of 1 MB or more sent from the readings page open a progress page.
- Two uploads run at once and 20 more can wait. After that, new ones get a 503.

## Home page with the daily pattern

**Added**
- A page for each home at `/homes/{id}`: a chart of average kW by hour, kWh on an average day, and weekday and weekend averages.
- Log lines when a home is added or deleted and when a CSV is uploaded. They use the home's id, not its name.
- A `dev` profile with more detailed logs. Changes to pages and CSS show on refresh.

## Upload readings from a CSV file

**Added**
- `POST /api/homes/{id}/readings/csv` and an upload form on the readings page, for files up to 60 MB.
- Reads `Timestamp,Power_kW`, `Date;Time;Global_active_power` and watts (`Power_W`). Rows with no power value are skipped.
- A bad line gives an error with its line number, and nothing from the file is saved.
- Tests run on GitHub Actions, and the project has an MIT license.

## Months, weekends and demand levels in the overview

**Added**
- Average kW per month, and for weekdays and weekends.
- `dailyKwh`, the energy used on an average day.
- Demand levels: below the home's median is low, from its 90th percentile up is high.

## Hourly usage overview

**Added**
- `GET /api/homes/{id}/overview` with the average kW for each hour, and the busiest and quietest hour.
- Hours with no readings are `null`, not `0`.

## Meter readings

**Added**
- Add and list a home's readings, with an optional date range. Sending the same time again replaces the old value.
- A readings page with a table, a date filter and a form.
- Deleting a home deletes its readings.

**Fixed**
- A bad item in a list of readings returned a 500. It's now a 400 that names the item.

## Homes and web page

**Added**
- REST API to list, add, view, update and delete homes, with input checks.
- A homes page at `/`.

**Fixed**
- Adding a home from the web page led to a 404, because Tomcat put `;jsessionid=...` in the redirect URL.
