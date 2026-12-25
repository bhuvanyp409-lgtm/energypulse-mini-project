package com.bhuvan.energypulse.service;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.RejectedExecutionException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.bhuvan.energypulse.dto.CsvUploadResponse;
import com.bhuvan.energypulse.dto.UploadJobResponse;
import com.bhuvan.energypulse.exception.CsvFormatException;
import com.bhuvan.energypulse.exception.HomeNotFoundException;
import com.bhuvan.energypulse.exception.UploadNotFoundException;
import com.bhuvan.energypulse.exception.UploadQueueFullException;
import com.bhuvan.energypulse.model.UploadJob;
import com.bhuvan.energypulse.repository.UploadJobRepository;

/** Runs CSV uploads on background threads and keeps track of their progress. */
@Service
public class UploadJobService {

    private static final Logger log = LoggerFactory.getLogger(UploadJobService.class);

    private final CsvUploadService uploads;
    private final ReadingService readings;
    private final UploadJobRepository jobs;
    private final ExecutorService executor;

    public UploadJobService(CsvUploadService uploads, ReadingService readings, UploadJobRepository jobs,
                            ExecutorService uploadExecutor) {
        this.uploads = uploads;
        this.readings = readings;
        this.jobs = jobs;
        this.executor = uploadExecutor;
    }

    /** Copies the file first, because Tomcat deletes its own copy when the request ends. */
    public UploadJobResponse submit(long homeId, InputStream file) throws IOException {
        readings.requireHome(homeId);
        Path copy = Files.createTempFile("energypulse-upload-", ".csv");
        try {
            Files.copy(file, copy, StandardCopyOption.REPLACE_EXISTING);
            return UploadJobResponse.from(start(homeId, copy));
        } catch (IOException | RuntimeException e) {
            delete(copy);
            throw e;
        }
    }

    public UploadJobResponse get(long homeId, long jobId) {
        readings.requireHome(homeId);
        return jobs.findById(jobId)
                .filter(job -> job.getHomeId() == homeId)
                .map(UploadJobResponse::from)
                .orElseThrow(() -> new UploadNotFoundException(jobId));
    }

    private UploadJob start(long homeId, Path copy) throws IOException {
        UploadJob job = jobs.create(homeId, Files.size(copy));
        try {
            CompletableFuture.supplyAsync(() -> run(job, copy), executor)
                    .whenComplete((result, error) -> {
                        delete(copy);
                        if (error == null) {
                            job.finish(result);
                        } else {
                            job.fail(describe(job, error));
                        }
                    });
        } catch (RejectedExecutionException e) {
            jobs.deleteById(job.getId());
            throw new UploadQueueFullException();
        }
        return job;
    }

    private CsvUploadResponse run(UploadJob job, Path copy) {
        job.start();
        try (InputStream in = new ProgressInputStream(Files.newInputStream(copy), job::progress)) {
            return uploads.upload(job.getHomeId(), in);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static String describe(UploadJob job, Throwable error) {
        Throwable cause = error instanceof CompletionException ? error.getCause() : error;
        if (cause instanceof CsvFormatException || cause instanceof HomeNotFoundException) {
            log.info("Upload {} for home {} failed: {}", job.getId(), job.getHomeId(), cause.getMessage());
            return cause.getMessage();
        }
        log.error("Upload {} for home {} failed", job.getId(), job.getHomeId(), cause);
        return "Something went wrong on the server. Try again.";
    }

    private static void delete(Path copy) {
        try {
            Files.deleteIfExists(copy);
        } catch (IOException e) {
            log.warn("Couldn't delete {}", copy, e);
        }
    }
}
