package com.bhuvan.energypulse.model;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.bhuvan.energypulse.dto.CsvUploadResponse;

class UploadJobTest {

    @Test
    void percentReaches100OnlyWhenDone() {
        UploadJob job = new UploadJob(1, 1, 200);
        assertThat(job.getPercent()).isZero();

        job.start();
        job.progress(50);
        assertThat(job.getPercent()).isEqualTo(25);
        job.progress(200);
        assertThat(job.getPercent()).isEqualTo(99);

        job.finish(new CsvUploadResponse(1, 3, 0, 0, 3));
        assertThat(job.getPercent()).isEqualTo(100);
    }

    @Test
    void emptyFileHasNoProgress() {
        assertThat(new UploadJob(1, 1, 0).getPercent()).isZero();
    }
}
