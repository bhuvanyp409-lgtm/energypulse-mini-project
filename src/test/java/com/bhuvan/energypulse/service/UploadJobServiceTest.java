package com.bhuvan.energypulse.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;

import com.bhuvan.energypulse.config.UploadConfig;
import com.bhuvan.energypulse.dto.CsvUploadResponse;
import com.bhuvan.energypulse.dto.HomeRequest;
import com.bhuvan.energypulse.dto.ParsedCsv;
import com.bhuvan.energypulse.dto.UploadJobResponse;
import com.bhuvan.energypulse.exception.HomeNotFoundException;
import com.bhuvan.energypulse.exception.UploadNotFoundException;
import com.bhuvan.energypulse.exception.UploadQueueFullException;
import com.bhuvan.energypulse.model.UploadStatus;
import com.bhuvan.energypulse.repository.InMemoryHomeRepository;
import com.bhuvan.energypulse.repository.InMemoryReadingRepository;
import com.bhuvan.energypulse.repository.InMemoryUploadJobRepository;

class UploadJobServiceTest {

    private static final LocalDateTime START = LocalDateTime.of(2025, 1, 1, 0, 0);

    private final InMemoryHomeRepository homeRepo = new InMemoryHomeRepository();
    private final InMemoryReadingRepository readingRepo = new InMemoryReadingRepository();
    private final ReadingService readings = new ReadingService(homeRepo, readingRepo);
    private final HomeService homes = new HomeService(homeRepo, Clock.systemUTC());
    private ExecutorService executor = new UploadConfig().uploadExecutor();
    private long flat;
    private long house;

    @BeforeEach
    void twoHomes() {
        flat = homes.create(new HomeRequest("Flat", null)).id();
        house = homes.create(new HomeRequest("House", null)).id();
    }

    @AfterEach
    void stopThreads() {
        executor.shutdownNow();
    }

    private UploadJobService service(CsvReadingParser parser) {
        return new UploadJobService(new CsvUploadService(readings, parser), readings,
                new InMemoryUploadJobRepository(), executor);
    }

    /** One-minute readings, all with the same kW. */
    private static InputStream minutes(int from, int count, double kw) {
        StringBuilder csv = new StringBuilder("Timestamp,Power_kW\n");
        for (int i = from; i < from + count; i++) {
            csv.append(START.plusMinutes(i)).append(',').append(kw).append('\n');
        }
        return new ByteArrayInputStream(csv.toString().getBytes(StandardCharsets.UTF_8));
    }

    private static UploadJobResponse waitFor(UploadJobService service, UploadJobResponse job) {
        return await().atMost(20, TimeUnit.SECONDS)
                .until(() -> service.get(job.homeId(), job.id()), found -> found.status().isFinished());
    }

    /** Each parse waits for the other, so this only passes if both are running at once. */
    private static CsvReadingParser meetingParser() {
        CyclicBarrier bothRunning = new CyclicBarrier(2);
        return new CsvReadingParser() {
            @Override
            public ParsedCsv parse(InputStream in) throws IOException {
                try {
                    bothRunning.await(10, TimeUnit.SECONDS);
                } catch (Exception e) {
                    throw new IllegalStateException("The other upload never started", e);
                }
                return super.parse(in);
            }
        };
    }

    @Test
    void twoUploadsAtOnceBothFinish() throws IOException {
        UploadJobService service = service(meetingParser());

        UploadJobResponse first = service.submit(flat, minutes(0, 20_000, 0.5));
        UploadJobResponse second = service.submit(house, minutes(0, 30_000, 1.5));

        UploadJobResponse firstDone = waitFor(service, first);
        assertThat(firstDone.status()).isEqualTo(UploadStatus.DONE);
        assertThat(firstDone.percent()).isEqualTo(100);
        assertThat(firstDone.result()).isEqualTo(new CsvUploadResponse(flat, 20_000, 0, 0, 20_000));
        assertThat(waitFor(service, second).result())
                .isEqualTo(new CsvUploadResponse(house, 30_000, 0, 0, 30_000));
        assertThat(readings.list(flat, null, null, Pageable.unpaged()).getContent()).hasSize(20_000).allMatch(r -> r.kw() == 0.5);
        assertThat(readings.list(house, null, null, Pageable.unpaged()).getContent()).hasSize(30_000).allMatch(r -> r.kw() == 1.5);
    }

    @Test
    void overlappingUploadsToOneHomeCountEachReadingOnce() throws IOException {
        UploadJobService service = service(meetingParser());

        UploadJobResponse first = service.submit(flat, minutes(0, 20_000, 0.5));
        UploadJobResponse second = service.submit(flat, minutes(10_000, 20_000, 0.5));

        CsvUploadResponse a = waitFor(service, first).result();
        CsvUploadResponse b = waitFor(service, second).result();
        assertThat(a.added() + b.added()).isEqualTo(30_000);
        assertThat(a.replaced() + b.replaced()).isEqualTo(10_000);
        assertThat(readings.list(flat, null, null, Pageable.unpaged()).getContent()).hasSize(30_000);
    }

    @Test
    void badFileFailsWithTheLineAndSavesNothing() throws IOException {
        UploadJobService service = service(new CsvReadingParser());
        InputStream file = new ByteArrayInputStream(
                "Timestamp,Power_kW\n2025-01-01 00:00,0.5\n2025-01-01 00:15,lots\n".getBytes(StandardCharsets.UTF_8));

        UploadJobResponse job = waitFor(service, service.submit(flat, file));

        assertThat(job.status()).isEqualTo(UploadStatus.FAILED);
        assertThat(job.error()).isEqualTo("Line 3: the power 'lots' isn't a number.");
        assertThat(job.result()).isNull();
        assertThat(readings.list(flat, null, null, Pageable.unpaged()).getContent()).isEmpty();
    }

    @Test
    void unexpectedErrorFailsTheJobWithoutDetails() throws IOException {
        UploadJobService service = service(new CsvReadingParser() {
            @Override
            public ParsedCsv parse(InputStream in) {
                throw new IllegalStateException("secret detail");
            }
        });

        UploadJobResponse job = waitFor(service, service.submit(flat, minutes(0, 1, 1)));

        assertThat(job.status()).isEqualTo(UploadStatus.FAILED);
        assertThat(job.error()).isEqualTo("Something went wrong on the server. Try again.");
    }

    @Test
    void fullQueueRefusesMoreUploads() throws IOException {
        executor.shutdownNow();
        executor = new ThreadPoolExecutor(1, 1, 0, TimeUnit.SECONDS, new ArrayBlockingQueue<>(1));
        CountDownLatch release = new CountDownLatch(1);
        UploadJobService service = service(new CsvReadingParser() {
            @Override
            public ParsedCsv parse(InputStream in) throws IOException {
                try {
                    release.await();
                } catch (InterruptedException e) {
                    throw new IllegalStateException(e);
                }
                return super.parse(in);
            }
        });
        UploadJobResponse running = service.submit(flat, minutes(0, 1, 1));
        UploadJobResponse waiting = service.submit(flat, minutes(1, 1, 1));

        assertThatThrownBy(() -> service.submit(flat, minutes(2, 1, 1)))
                .isInstanceOf(UploadQueueFullException.class);
        assertThat(service.get(flat, waiting.id()).status()).isEqualTo(UploadStatus.QUEUED);

        release.countDown();
        assertThat(waitFor(service, running).status()).isEqualTo(UploadStatus.DONE);
        assertThat(waitFor(service, waiting).status()).isEqualTo(UploadStatus.DONE);
    }

    @Test
    void aJobIsOnlyVisibleThroughItsOwnHome() throws IOException {
        UploadJobService service = service(new CsvReadingParser());
        UploadJobResponse job = service.submit(flat, minutes(0, 1, 1));

        assertThatThrownBy(() -> service.get(house, job.id())).isInstanceOf(UploadNotFoundException.class);
        assertThatThrownBy(() -> service.submit(99, minutes(0, 1, 1))).isInstanceOf(HomeNotFoundException.class);
    }
}
