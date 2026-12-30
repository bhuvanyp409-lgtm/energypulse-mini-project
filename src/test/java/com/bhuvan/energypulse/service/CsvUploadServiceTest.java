package com.bhuvan.energypulse.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Clock;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;

import com.bhuvan.energypulse.dto.CsvUploadResponse;
import com.bhuvan.energypulse.dto.HomeRequest;
import com.bhuvan.energypulse.exception.CsvFormatException;
import com.bhuvan.energypulse.exception.HomeNotFoundException;
import com.bhuvan.energypulse.repository.InMemoryHomeRepository;
import com.bhuvan.energypulse.repository.InMemoryReadingRepository;

class CsvUploadServiceTest {

    private ReadingService readings;
    private CsvUploadService service;
    private long flat;

    @BeforeEach
    void setUp() {
        InMemoryHomeRepository homeRepo = new InMemoryHomeRepository();
        InMemoryReadingRepository readingRepo = new InMemoryReadingRepository();
        readings = new ReadingService(homeRepo, readingRepo);
        service = new CsvUploadService(readings, new CsvReadingParser());
        flat = new HomeService(homeRepo, Clock.systemUTC()).create(new HomeRequest("Flat", null)).id();
    }

    private static InputStream file(String rows) {
        return new ByteArrayInputStream(("Timestamp,Power_kW\n" + rows).getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void countsAddedReplacedAndSkipped() throws IOException {
        service.upload(flat, file("2025-01-01 00:00,0.5\n"));

        CsvUploadResponse result = service.upload(flat,
                file("2025-01-01 00:00,0.7\n2025-01-01 00:15,0.6\n2025-01-01 00:30,?\n"));

        assertThat(result).isEqualTo(new CsvUploadResponse(flat, 1, 1, 1, 2));
        assertThat(readings.list(flat, null, null, Pageable.unpaged()).getContent().get(0).kw()).isEqualTo(0.7);
    }

    @Test
    void badLastLineSavesNothing() {
        assertThatThrownBy(() -> service.upload(flat, file("2025-01-01 00:00,0.5\n2025-01-01 00:15,oops\n")))
                .isInstanceOf(CsvFormatException.class);

        assertThat(readings.list(flat, null, null, Pageable.unpaged()).getContent()).isEmpty();
    }

    @Test
    void unknownHomeIsReportedBeforeTheFileIsRead() {
        assertThatThrownBy(() -> service.upload(99, file("not a reading\n")))
                .isInstanceOf(HomeNotFoundException.class);
    }
}
