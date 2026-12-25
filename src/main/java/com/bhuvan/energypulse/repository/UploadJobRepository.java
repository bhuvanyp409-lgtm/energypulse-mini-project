package com.bhuvan.energypulse.repository;

import java.util.Optional;

import com.bhuvan.energypulse.model.UploadJob;

public interface UploadJobRepository {

    UploadJob create(long homeId, long totalBytes);

    Optional<UploadJob> findById(long id);

    void deleteById(long id);
}
