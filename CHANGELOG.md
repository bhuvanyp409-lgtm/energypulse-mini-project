# Changelog

Newest first.

## 2026-12-23: Upload readings from a CSV file

**Added**
- `POST /api/homes/{id}/readings/csv` and an upload form on the readings page, for files up to 60 MB.
- Reads `Timestamp,Power_kW`, `Date;Time;Global_active_power` and watts (`Power_W`). Rows with no power value are skipped.
- A bad line gives an error with its line number, and nothing from the file is saved.
- Tests run on GitHub Actions, and the project has an MIT license.

## 2026-12-22: Months, weekends and demand levels in the overview

**Added**
- Average kW per month, and for weekdays and weekends.
- `dailyKwh`, the energy used on an average day.
- Demand levels: below the home's median is low, from its 90th percentile up is high.

## 2026-12-21: Hourly usage overview

**Added**
- `GET /api/homes/{id}/overview` with the average kW for each hour, and the busiest and quietest hour.
- Hours with no readings are `null`, not `0`.

## 2026-12-20: Meter readings

**Added**
- Add and list a home's readings, with an optional date range. Sending the same time again replaces the old value.
- A readings page with a table, a date filter and a form.
- Deleting a home deletes its readings.

**Fixed**
- A bad item in a list of readings returned a 500. It's now a 400 that names the item.

## 2026-12-19: Homes and web page

**Added**
- REST API to list, add, view, update and delete homes, with input checks.
- A homes page at `/`.

**Fixed**
- Adding a home from the web page led to a 404, because Tomcat put `;jsessionid=...` in the redirect URL.
