package com.bhuvan.energypulse.dto;

import com.bhuvan.energypulse.model.UploadJob;
import com.bhuvan.energypulse.model.UploadStatus;

/** result is null until the upload is done, and error is null unless it failed. */
public record UploadJobResponse(long id, long homeId, UploadStatus status, int percent,
                                CsvUploadResponse result, String error) {

    public static UploadJobResponse from(UploadJob job) {
        return new UploadJobResponse(job.getId(), job.getHomeId(), job.getStatus(), job.getPercent(),
                job.getResult(), job.getError());
    }
}
