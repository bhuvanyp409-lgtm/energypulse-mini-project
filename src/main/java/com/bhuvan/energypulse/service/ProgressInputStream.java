package com.bhuvan.energypulse.service;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.function.LongConsumer;

/** Reports how many bytes have been read so far. */
class ProgressInputStream extends FilterInputStream {

    private final LongConsumer onProgress;
    private long bytesRead;

    ProgressInputStream(InputStream in, LongConsumer onProgress) {
        super(in);
        this.onProgress = onProgress;
    }

    @Override
    public int read() throws IOException {
        int value = super.read();
        if (value >= 0) {
            report(1);
        }
        return value;
    }

    @Override
    public int read(byte[] buffer, int offset, int length) throws IOException {
        int count = super.read(buffer, offset, length);
        if (count > 0) {
            report(count);
        }
        return count;
    }

    private void report(int count) {
        bytesRead += count;
        onProgress.accept(bytesRead);
    }
}
