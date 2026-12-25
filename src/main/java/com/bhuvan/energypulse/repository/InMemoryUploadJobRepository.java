package com.bhuvan.energypulse.repository;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.stereotype.Repository;

import com.bhuvan.energypulse.model.UploadJob;

/** Keeps upload jobs in memory. The oldest finished ones are dropped once there are more than 100. */
@Repository
public class InMemoryUploadJobRepository implements UploadJobRepository {

    static final int MAX_JOBS = 100;

    private final Map<Long, UploadJob> jobs = new ConcurrentSkipListMap<>();
    private final AtomicLong nextId = new AtomicLong(1);

    @Override
    public UploadJob create(long homeId, long totalBytes) {
        UploadJob job = new UploadJob(nextId.getAndIncrement(), homeId, totalBytes);
        jobs.put(job.getId(), job);
        dropOldest();
        return job;
    }

    @Override
    public Optional<UploadJob> findById(long id) {
        return Optional.ofNullable(jobs.get(id));
    }

    @Override
    public void deleteById(long id) {
        jobs.remove(id);
    }

    private void dropOldest() {
        jobs.values().stream()
                .filter(job -> job.getStatus().isFinished())
                .limit(Math.max(0, jobs.size() - MAX_JOBS))
                .forEach(job -> jobs.remove(job.getId()));
    }
}
