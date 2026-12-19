package com.bhuvan.energypulse.exception;

import java.util.LinkedHashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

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

    /** The body wasn't valid JSON at all. */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> unreadable(HttpMessageNotReadableException ex) {
        return respond(HttpStatus.BAD_REQUEST,
                ApiError.of(400, "Send the details as JSON, like {\"name\": \"My flat\"}."));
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
