package com.bhuvan.energypulse.service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

import com.bhuvan.energypulse.dto.ParsedCsv;
import com.bhuvan.energypulse.exception.CsvFormatException;
import com.bhuvan.energypulse.model.MeterReading;

/**
 * Reads meter readings from a CSV file. The header decides the layout.
 * Rows with a blank or "?" power are skipped; any other bad row rejects the file.
 */
@Component
public class CsvReadingParser {

    private static final Set<String> TIMESTAMP_NAMES =
            Set.of("timestamp", "datetime", "date_time", "time_stamp", "reading_time");
    private static final Set<String> KW_NAMES =
            Set.of("power_kw", "kw", "global_active_power", "active_power", "power", "usage_kw", "load_kw");
    private static final Set<String> WATT_NAMES = Set.of("power_w", "w", "watts", "power_watts", "usage_w");
    private static final Set<String> MISSING = Set.of("", "?", "na", "null");

    /** More than a home can draw, so it's probably watts in a kW column. */
    private static final double MAX_KW = 100;

    // STRICT rejects dates like 31/02/2025. It needs uuuu, not yyyy.
    private static final DateTimeFormatter YEAR_FIRST =
            DateTimeFormatter.ofPattern("uuuu-M-d H:mm[:ss]").withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter DAY_FIRST =
            DateTimeFormatter.ofPattern("d/M/uuuu H:mm[:ss]").withResolverStyle(ResolverStyle.STRICT);

    /** time is -1 when the date column includes the time. */
    private record Layout(String separator, int columns, int date, int time, int power, boolean watts) {
    }

    public ParsedCsv parse(InputStream in) throws IOException {
        BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
        String header = reader.readLine();
        if (header == null) {
            throw new CsvFormatException("The file is empty.");
        }
        Layout layout = readHeader(header);

        List<MeterReading> readings = new ArrayList<>();
        int skipped = 0;
        int lineNumber = 1;
        String line;
        while ((line = reader.readLine()) != null) {
            lineNumber++;
            if (line.isBlank()) {
                continue;
            }
            List<String> cells = split(line, layout.separator());
            // Otherwise "0,57" in a comma file would be read as 0 kW.
            if (cells.size() != layout.columns()) {
                throw new CsvFormatException(lineNumber, "expected " + layout.columns()
                        + " columns like the header, but found " + cells.size() + ".");
            }
            LocalDateTime time = readTime(cells, layout, lineNumber);
            String power = cells.get(layout.power());
            if (MISSING.contains(power.toLowerCase(Locale.ROOT))) {
                skipped++;
                continue;
            }
            readings.add(new MeterReading(time, readKw(power, layout.watts(), lineNumber)));
        }
        if (readings.isEmpty()) {
            throw new CsvFormatException("The file has no readings in it.");
        }
        return new ParsedCsv(readings, skipped);
    }

    private static Layout readHeader(String header) {
        // Excel adds a BOM to UTF-8 files.
        String text = header.startsWith("\uFEFF") ? header.substring(1) : header;
        String separator = text.contains(";") ? ";" : ",";
        List<String> names = split(text, separator).stream().map(CsvReadingParser::simplify).toList();

        int date = indexOfAny(names, TIMESTAMP_NAMES);
        int time = -1;
        if (date < 0) {
            date = names.indexOf("date");
            time = names.indexOf("time");
            if (date < 0 || time < 0) {
                throw new CsvFormatException(1,
                        "couldn't find the time of each reading. Name the column Timestamp, or use Date and Time.");
            }
        }
        int kw = indexOfAny(names, KW_NAMES);
        int power = kw >= 0 ? kw : indexOfAny(names, WATT_NAMES);
        if (power < 0) {
            throw new CsvFormatException(1,
                    "couldn't find a power column. Name it Power_kW or Global_active_power, or Power_W for watts.");
        }
        return new Layout(separator, names.size(), date, time, power, kw < 0);
    }

    private static LocalDateTime readTime(List<String> cells, Layout layout, int lineNumber) {
        String text = cells.get(layout.date());
        if (layout.time() >= 0) {
            text += " " + cells.get(layout.time());
        }
        try {
            return LocalDateTime.parse(text.replace('T', ' '), text.contains("/") ? DAY_FIRST : YEAR_FIRST);
        } catch (DateTimeParseException e) {
            throw new CsvFormatException(lineNumber, "couldn't read the time '" + shorten(text)
                    + "'. Write it like 2025-01-31 18:30 or 31/1/2025 18:30.");
        }
    }

    private static double readKw(String text, boolean watts, int lineNumber) {
        double kw;
        try {
            // Double.parseDouble would accept "NaN" and "Infinity".
            BigDecimal value = new BigDecimal(text);
            kw = (watts ? value.movePointLeft(3) : value).doubleValue();
        } catch (NumberFormatException e) {
            throw new CsvFormatException(lineNumber, "the power '" + shorten(text) + "' isn't a number.");
        }
        if (kw < 0) {
            throw new CsvFormatException(lineNumber, "the power can't be negative (" + shorten(text) + ").");
        }
        if (kw >= MAX_KW) {
            throw new CsvFormatException(lineNumber, "the power " + shorten(text) + (watts ? " W" : " kW")
                    + " is too high for a home." + (watts ? "" : " If it's in watts, name the column Power_W."));
        }
        return kw;
    }

    /** -1 keeps empty cells at the end of the row. */
    private static List<String> split(String line, String separator) {
        return Arrays.stream(line.split(Pattern.quote(separator), -1)).map(CsvReadingParser::unquote).toList();
    }

    private static String unquote(String cell) {
        String text = cell.strip();
        boolean quoted = text.length() >= 2 && text.startsWith("\"") && text.endsWith("\"");
        return quoted ? text.substring(1, text.length() - 1).strip() : text;
    }

    private static String simplify(String name) {
        return name.toLowerCase(Locale.ROOT).replaceAll("[()]", "").strip().replaceAll("\\s+", "_");
    }

    private static int indexOfAny(List<String> names, Set<String> wanted) {
        for (int i = 0; i < names.size(); i++) {
            if (wanted.contains(names.get(i))) {
                return i;
            }
        }
        return -1;
    }

    private static String shorten(String text) {
        return text.length() <= 40 ? text : text.substring(0, 40) + "...";
    }
}
