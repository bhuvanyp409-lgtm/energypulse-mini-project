# Changelog

Newest first.

## 2026-12-23: Upload readings from a CSV file

**Added**
- GitHub Actions runs the tests on every push and pull request.
- MIT license.
- `POST /api/homes/{id}/readings/csv` loads a CSV file into a home, and the readings page has an upload form that does the same.
- Three layouts work as they are: `Timestamp,Power_kW`, `Date;Time;Global_active_power`, and power in watts (`Power_W`), which is converted to kW. Dates can be `2025-01-31` or `31/1/2025` (day first).
- If a line can't be read, the error gives its number and the problem, for example `Line 3: the power 'lots' isn't a number.` Nothing from that file is saved.
- Rows with no power value (blank or `?`) are skipped, and the reply says how many.
- Files can be up to 60 MB. A bigger one gets a clear 413 error.

## 2026-12-22: Months, weekends and demand levels in the overview

**Added**
- `GET /api/homes/{id}/overview` now also shows the average kW for each month that has readings. The same month in different years is averaged together.
- Weekday and weekend averages (`weekdayKw`, `weekendKw`). If a home has no readings for one of them, it is `null` instead of `0`.
- `dailyKwh`: the energy used on an average day, worked out as the average kW times 24 hours.
- Demand levels based on the home's own readings: below `lowBelow` (the median) is low, `highFrom` (the 90th percentile) and up is high, and anything between is moderate.

## 2026-12-21: Hourly usage overview

**Added**
- `GET /api/homes/{id}/overview` gives a home's usage at a glance: how many readings it has, the first and last day, the average kW, and the average kW for each of the 24 hours of the day.
- The overview names the busiest and the quietest hour. If two hours tie, the earlier one is shown.
- Hours with no readings show `null` instead of `0`, so a gap in the data isn't mistaken for zero use. A home with no readings yet gets an empty overview, not an error.

## 2026-12-20: Meter readings

**Added**
- Meter readings for each home: a time and a power value in kW.
- `POST /api/homes/{id}/readings` takes a list of readings. Sending the same time again replaces the old value instead of adding a duplicate.
- `GET /api/homes/{id}/readings?from=&to=` returns readings oldest first. `from` and `to` are whole days, so `to=2025-01-01` includes all of 1 January.
- Readings page at `/homes/{id}/readings`: a table, a date filter and a form to add one reading.
- Deleting a home now deletes its readings too.

**Fixed**
- A bad item inside a list of readings returned error 500. It now returns 400 and names the item, for example `"[1].kw": "Power can't be negative."`.

## 2026-12-19: Homes, web page and project layout

**Added**
- Spring Boot project with a REST API for homes: list, add, view, update, delete.
- Input checks with Bean Validation, and one JSON error format for every error.
- Homes web page at `/`, built with Thymeleaf and CSS: list homes, add one, delete one, with form errors shown next to the field.
- Code organised into `controller/`, `service/`, `repository/`, `model/`, `dto/`, `exception/` and `config/`.

**Fixed**
- Adding a home from the web page led to a 404, because Tomcat put `;jsessionid=...` in the redirect URL. Sessions now use cookies only.
