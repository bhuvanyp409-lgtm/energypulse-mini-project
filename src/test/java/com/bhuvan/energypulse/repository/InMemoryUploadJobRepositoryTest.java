package com.bhuvan.energypulse.repository;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.bhuvan.energypulse.model.UploadJob;

class InMemoryUploadJobRepositoryTest {

    private final InMemoryUploadJobRepository jobs = new InMemoryUploadJobRepository();

    @Test
    void dropsTheOldestFinishedJobButKeepsRunningOnes() {
        UploadJob running = jobs.create(1, 10);
        running.start();
        UploadJob finished = jobs.create(1, 10);
        finished.fail("bad file");

        for (int i = 2; i < InMemoryUploadJobRepository.MAX_JOBS + 1; i++) {
            jobs.create(1, 10);
        }

        assertThat(jobs.findById(running.getId())).contains(running);
        assertThat(jobs.findById(finished.getId())).isEmpty();
    }
}
