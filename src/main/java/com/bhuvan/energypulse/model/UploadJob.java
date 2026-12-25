package com.bhuvan.energypulse.model;

import com.bhuvan.energypulse.dto.CsvUploadResponse;

/**
 * One background upload. A worker thread writes it while web requests read it,
 * so status is always written last and read first.
 */
public class UploadJob {

    private final long id;
    private final long homeId;
    private final long totalBytes;

    private volatile long bytesRead;
    private volatile CsvUploadResponse result;
    private volatile String error;
    private volatile UploadStatus status = UploadStatus.QUEUED;

    public UploadJob(long id, long homeId, long totalBytes) {
        this.id = id;
        this.homeId = homeId;
        this.totalBytes = totalBytes;
    }

    public void start() {
        status = UploadStatus.RUNNING;
    }

    public void progress(long bytesRead) {
        this.bytesRead = bytesRead;
    }

    public void finish(CsvUploadResponse result) {
        this.result = result;
        status = UploadStatus.DONE;
    }

    public void fail(String error) {
        this.error = error;
        status = UploadStatus.FAILED;
    }

    /** Stays at 99 until the readings are saved. */
    public int getPercent() {
        if (status == UploadStatus.DONE) {
            return 100;
        }
        return totalBytes == 0 ? 0 : (int) Math.min(99, bytesRead * 100 / totalBytes);
    }

    public long getId() {
        return id;
    }

    public long getHomeId() {
        return homeId;
    }

    public UploadStatus getStatus() {
        return status;
    }

    public CsvUploadResponse getResult() {
        return result;
    }

    public String getError() {
        return error;
    }
}
