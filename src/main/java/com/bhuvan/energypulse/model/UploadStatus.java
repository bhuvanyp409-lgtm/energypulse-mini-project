package com.bhuvan.energypulse.model;

public enum UploadStatus {
    QUEUED, RUNNING, DONE, FAILED;

    public boolean isFinished() {
        return this == DONE || this == FAILED;
    }
}
