package com.bhuvan.energypulse.exception;

import java.util.LinkedHashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

import com.bhuvan.energypulse.dto.ApiError;

/**
 * Turns exceptions thrown in the JSON API controllers into clear JSON errors,
 * so no controller needs its own try/catch.
 *
 * annotations = RestController.class limits it to @RestController classes;
 * the web pages (HomePageController) show errors on the page instead.
 */
@RestControllerAdvice(annotations = RestController.class)
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(HomeNotFoundException.class)
    public ResponseEntity<ApiError> notFound(HomeNotFoundException ex) {
        return respond(HttpStatus.NOT_FOUND, ApiError.of(404, ex.getMessage()));
    }

    /** A @Valid rule failed, e.g. a blank name. Lists every field that failed. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> invalid(MethodArgumentNotValidException ex) {
        Map<String, String> fields = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(e -> fields.putIfAbsent(e.getField(), e.getDefaultMessage()));
        return respond(HttpStatus.BAD_REQUEST,
                new ApiError(400, "Some fields need fixing.", fields));
    }

    /**
     * A rule on a method parameter failed, e.g. an empty list of readings, or
     * one reading inside the list with a negative kW. For list elements the
     * field name says which one: "[2].kw" is the third reading's kW.
     */
    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ApiError> invalidParameter(HandlerMethodValidationException ex) {
        Map<String, String> fields = new LinkedHashMap<>();
        ex.getParameterValidationResults().forEach(result -> {
            String param = result.getMethodParameter().getParameterName();
            if (result instanceof ParameterErrors errors) {
                // An element of a list (or a bean): one entry per field that failed.
                String prefix = errors.getContainerIndex() != null ? "[" + errors.getContainerIndex() + "]." : "";
                errors.getFieldErrors().forEach(e -> fields.putIfAbsent(prefix + e.getField(), e.getDefaultMessage()));
            } else {
                // A rule on the parameter itself, like @NotEmpty on the list.
                result.getResolvableErrors().forEach(e -> fields.putIfAbsent(param, e.getDefaultMessage()));
            }
        });
        return respond(HttpStatus.BAD_REQUEST, new ApiError(400, "Some fields need fixing.", fields));
    }

    /** e.g. ?from=2025-03-01&to=2025-01-01 */
    @ExceptionHandler(InvalidDateRangeException.class)
    public ResponseEntity<ApiError> badRange(InvalidDateRangeException ex) {
        return respond(HttpStatus.BAD_REQUEST, ApiError.of(400, ex.getMessage()));
    }

    /** An uploaded CSV has a line that can't be read; the message says which. */
    @ExceptionHandler(CsvFormatException.class)
    public ResponseEntity<ApiError> badCsv(CsvFormatException ex) {
        return respond(HttpStatus.BAD_REQUEST, ApiError.of(400, ex.getMessage()));
    }

    /** An upload with no "file" part, or a body that isn't a form upload at all. */
    @ExceptionHandler({MissingServletRequestPartException.class, MultipartException.class})
    public ResponseEntity<ApiError> noFile(Exception ex) {
        return respond(HttpStatus.BAD_REQUEST,
                ApiError.of(400, "Send the CSV as a form upload, in a part named 'file'."));
    }

    /** Over spring.servlet.multipart.max-file-size. Spring picks this over noFile() as the closer match. */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiError> tooBig(MaxUploadSizeExceededException ex) {
        return respond(HttpStatus.CONTENT_TOO_LARGE,
                ApiError.of(413, "That file is too big. Upload a shorter period, such as one year."));
    }

    /** The body wasn't valid JSON, or a value had the wrong type (like "kw": "lots"). */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> unreadable(HttpMessageNotReadableException ex) {
        return respond(HttpStatus.BAD_REQUEST, ApiError.of(400,
                "Couldn't read the JSON. Check the brackets and quotes, and write times like 2025-01-01T00:15."));
    }

    /** e.g. GET /api/homes/abc where a number was expected. */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> typeMismatch(MethodArgumentTypeMismatchException ex) {
        return respond(HttpStatus.BAD_REQUEST,
                ApiError.of(400, "'" + ex.getValue() + "' isn't a valid " + ex.getName() + "."));
    }

    /** Anything we didn't expect: log the details, tell the client only that it failed. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> unexpected(Exception ex) {
        log.error("Unexpected error", ex);
        return respond(HttpStatus.INTERNAL_SERVER_ERROR,
                ApiError.of(500, "Something went wrong on the server. Try again."));
    }

    private static ResponseEntity<ApiError> respond(HttpStatus status, ApiError body) {
        return ResponseEntity.status(status).body(body);
    }
}
