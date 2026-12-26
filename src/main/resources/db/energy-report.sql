-- The usage overview for one home, in three tables. Run it with:
-- psql -d energypulse -v home_id=1 -f src/main/resources/db/energy-report.sql

-- Summary
WITH home_readings AS (
    SELECT ts, kw FROM readings WHERE home_id = :home_id
),
by_hour AS (
    SELECT EXTRACT(HOUR FROM ts)::int AS hour, AVG(kw) AS kw
    FROM home_readings
    GROUP BY 1
)
SELECT COUNT(*)                                  AS readings,
       MIN(ts)::date                             AS first_day,
       MAX(ts)::date                             AS last_day,
       ROUND(AVG(kw)::numeric, 3)                AS average_kw,
       ROUND((AVG(kw) * 24)::numeric, 1)         AS daily_kwh,
       (SELECT hour FROM by_hour ORDER BY kw DESC, hour LIMIT 1) AS busiest_hour,
       (SELECT hour FROM by_hour ORDER BY kw, hour LIMIT 1)      AS quietest_hour,
       ROUND((AVG(kw) FILTER (WHERE EXTRACT(ISODOW FROM ts) < 6))::numeric, 3)  AS weekday_kw,
       ROUND((AVG(kw) FILTER (WHERE EXTRACT(ISODOW FROM ts) >= 6))::numeric, 3) AS weekend_kw,
       ROUND((PERCENTILE_CONT(0.5) WITHIN GROUP (ORDER BY kw))::numeric, 3)     AS low_below,
       ROUND((PERCENTILE_CONT(0.9) WITHIN GROUP (ORDER BY kw))::numeric, 3)     AS high_from
FROM home_readings;

-- Average kW by hour, with an empty value for hours that have no readings
SELECT h.hour, ROUND(AVG(r.kw)::numeric, 3) AS kw
FROM generate_series(0, 23) AS h(hour)
LEFT JOIN readings r ON r.home_id = :home_id AND EXTRACT(HOUR FROM r.ts) = h.hour
GROUP BY h.hour
ORDER BY h.hour;

-- Average kW by month, with the same month in different years together
SELECT TO_CHAR(MIN(ts), 'Mon') AS month, ROUND(AVG(kw)::numeric, 3) AS kw
FROM readings
WHERE home_id = :home_id
GROUP BY EXTRACT(MONTH FROM ts)
ORDER BY EXTRACT(MONTH FROM ts);
