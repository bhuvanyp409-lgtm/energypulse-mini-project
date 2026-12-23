package com.bhuvan.energypulse.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import com.bhuvan.energypulse.dto.ParsedCsv;
import com.bhuvan.energypulse.exception.CsvFormatException;
import com.bhuvan.energypulse.model.MeterReading;

/** The three file layouts, and the line number and problem for files that can't be read. */
class CsvReadingParserTest {

    private final CsvReadingParser parser = new CsvReadingParser();

    private ParsedCsv parse(String csv) throws IOException {
        return parser.parse(new ByteArrayInputStream(csv.getBytes(StandardCharsets.UTF_8)));
    }

    private static MeterReading at(String time, double kw) {
        return new MeterReading(LocalDateTime.parse(time), kw);
    }

    @Test
    void readsTimestampAndKw() throws IOException {
        ParsedCsv csv = parse("Timestamp,Power_kW\n2025-01-01 00:00,0.57\n2025-01-01T00:15:30,0.689\n");

        assertThat(csv.readings()).containsExactly(at("2025-01-01T00:00", 0.57), at("2025-01-01T00:15:30", 0.689));
        assertThat(csv.skipped()).isZero();
    }

    @Test
    void readsSeparateDateAndTimeWithSemicolonsAndSkipsGaps() throws IOException {
        ParsedCsv csv = parse("""
                Date;Time;Global_active_power;Global_reactive_power;Voltage;Sub_metering_3
                16/12/2006;17:24:00;4.216;0.418;234.840;17.000
                16/12/2006;17:25:00;?;?;?;
                1/2/2007;00:00:00;0.326;0.128;243.150;0.000
                """);

        // 1/2/2007 is 1 February: the day comes first.
        assertThat(csv.readings()).containsExactly(at("2006-12-16T17:24", 4.216), at("2007-02-01T00:00", 0.326));
        assertThat(csv.skipped()).isEqualTo(1);
    }

    @Test
    void turnsWattsIntoKw() throws IOException {
        assertThat(parse("Timestamp,Power_W\n2025-01-01 00:00,570\n").readings())
                .containsExactly(at("2025-01-01T00:00", 0.57));
    }

    @Test
    void copesWithExcelMarkQuotesWindowsLineEndsAndBlankLines() throws IOException {
        ParsedCsv csv = parse("\uFEFF\"Timestamp\",\"Power (kW)\"\r\n\"2025-01-01 00:00\",\"0.57\"\r\n\r\n");

        assertThat(csv.readings()).containsExactly(at("2025-01-01T00:00", 0.57));
    }

    @Test
    void readsTheSampleFile() throws IOException {
        try (InputStream in = Files.newInputStream(Path.of("samples/example_flat_15min.csv"))) {
            assertThat(parser.parse(in).readings()).hasSize(4032);
        }
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            2025-01-01 00:15,lots    | the power 'lots' isn't a number.
            2025-01-01 00:15,NaN     | the power 'NaN' isn't a number.
            2025-01-01 00:15,-1      | the power can't be negative (-1).
            2025-01-01 00:15,570     | the power 570 kW is too high for a home.
            2025-02-30 00:15,0.5     | couldn't read the time '2025-02-30 00:15'.
            yesterday,0.5            | couldn't read the time 'yesterday'.
            2025-01-01 00:15,0,57    | expected 2 columns like the header, but found 3.
            2025-01-01 00:15         | expected 2 columns like the header, but found 1.
            """)
    void badRowNamesTheLineAndTheProblem(String row, String problem) {
        // The blank third line still counts, so the number matches a text editor.
        assertThatThrownBy(() -> parse("Timestamp,Power_kW\n2025-01-01 00:00,0.5\n\n" + row + "\n"))
                .isInstanceOf(CsvFormatException.class)
                .hasMessageStartingWith("Line 4: " + problem);
    }

    @Test
    void headerWithoutTimeOrPowerIsRefused() {
        assertThatThrownBy(() -> parse("Date,Power_kW\n2025-01-01,0.5\n"))
                .hasMessageStartingWith("Line 1: couldn't find the time of each reading.");
        assertThatThrownBy(() -> parse("Timestamp,Voltage\n2025-01-01 00:00,230\n"))
                .hasMessageStartingWith("Line 1: couldn't find a power column.");
    }

    @ParameterizedTest
    @ValueSource(strings = {"Timestamp,Power_kW\n", "Timestamp,Power_kW\n2025-01-01 00:00,?\n"})
    void fileWithNoReadingsIsRefused(String csv) {
        assertThatThrownBy(() -> parse(csv)).hasMessage("The file has no readings in it.");
    }

    @Test
    void emptyFileIsRefused() {
        assertThatThrownBy(() -> parse("")).hasMessage("The file is empty.");
    }
}
