package com.bhuvan.energypulse.exception;

/** A CSV that can't be read. Line numbers count the header as line 1. */
public class CsvFormatException extends RuntimeException {

    public CsvFormatException(int line, String problem) {
        super("Line " + line + ": " + problem);
    }

    /** For problems with the whole file. */
    public CsvFormatException(String problem) {
        super(problem);
    }
}
