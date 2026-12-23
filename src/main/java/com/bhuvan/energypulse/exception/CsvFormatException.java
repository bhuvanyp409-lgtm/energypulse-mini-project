package com.bhuvan.energypulse.exception;

/**
 * An uploaded CSV can't be read. The message starts with the line number, as
 * a text editor shows it (the header is line 1), so the person can go
 * straight to the problem. The client can fix the file, so it becomes a 400.
 */
public class CsvFormatException extends RuntimeException {

    public CsvFormatException(int line, String problem) {
        super("Line " + line + ": " + problem);
    }

    /** For problems with the file as a whole, where no single line is to blame. */
    public CsvFormatException(String problem) {
        super(problem);
    }
}
