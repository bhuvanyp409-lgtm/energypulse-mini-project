package com.bhuvan.energypulse.exception;

import java.util.LinkedHashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

import com.bhuvan.energypulse.dto.ApiError;

/** Turns exceptions from the JSON API into JSON errors. Web pages show their own. */
@RestControllerAdvice(annotations = RestController.class)
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler({HomeNotFoundException.class, UploadNotFoundException.class})
    public ResponseEntity<ApiError> notFound(RuntimeException ex) {
        return respond(HttpStatus.NOT_FOUND, ApiError.of(404, ex.getMessage()));
    }

    @ExceptionHandler({NotEnoughReadingsException.class, ModelNotTrainedException.class})
    public ResponseEntity<ApiError> notReady(RuntimeException ex) {
        return respond(HttpStatus.CONFLICT, ApiError.of(409, ex.getMessage()));
    }

    @ExceptionHandler(UploadQueueFullException.class)
    public ResponseEntity<ApiError> queueFull(UploadQueueFullException ex) {
        return respond(HttpStatus.SERVICE_UNAVAILABLE, ApiError.of(503, ex.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> invalid(MethodArgumentNotValidException ex) {
        Map<String, String> fields = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(e -> fields.putIfAbsent(e.getField(), e.getDefaultMessage()));
        return respond(HttpStatus.BAD_REQUEST,
                new ApiError(400, "Some fields need fixing.", fields));
    }

    /** Validation errors on parameters. For a list, "[2].kw" is the third item's kw. */
    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ApiError> invalidParameter(HandlerMethodValidationException ex) {
        Map<String, String> fields = new LinkedHashMap<>();
        ex.getParameterValidationResults().forEach(result -> {
            String param = result.getMethodParameter().getParameterName();
            if (result instanceof ParameterErrors errors) {
                String prefix = errors.getContainerIndex() != null ? "[" + errors.getContainerIndex() + "]." : "";
                errors.getFieldErrors().forEach(e -> fields.putIfAbsent(prefix + e.getField(), e.getDefaultMessage()));
            } else {
                result.getResolvableErrors().forEach(e -> fields.putIfAbsent(param, e.getDefaultMessage()));
            }
        });
        return respond(HttpStatus.BAD_REQUEST, new ApiError(400, "Some fields need fixing.", fields));
    }

    @ExceptionHandler({InvalidDateRangeException.class, InvalidPageRequestException.class})
    public ResponseEntity<ApiError> badQuery(RuntimeException ex) {
        return respond(HttpStatus.BAD_REQUEST, ApiError.of(400, ex.getMessage()));
    }

    @ExceptionHandler(CsvFormatException.class)
    public ResponseEntity<ApiError> badCsv(CsvFormatException ex) {
        return respond(HttpStatus.BAD_REQUEST, ApiError.of(400, ex.getMessage()));
    }

    /** The database refused a value, such as an infinite kW or the year 999999. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiError> refused(DataIntegrityViolationException ex) {
        log.warn("Refused by the database", ex);
        return respond(HttpStatus.BAD_REQUEST, ApiError.of(400, "One of the values is out of range."));
    }

    /** No "file" part, or not a form upload at all. */
    @ExceptionHandler({MissingServletRequestPartException.class, MultipartException.class})
    public ResponseEntity<ApiError> noFile(Exception ex) {
        return respond(HttpStatus.BAD_REQUEST,
                ApiError.of(400, "Send the CSV as a form upload, in a part named 'file'."));
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiError> tooBig(MaxUploadSizeExceededException ex) {
        return respond(HttpStatus.CONTENT_TOO_LARGE,
                ApiError.of(413, "That file is too big. Upload a shorter period, such as one year."));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> unreadable(HttpMessageNotReadableException ex) {
        return respond(HttpStatus.BAD_REQUEST, ApiError.of(400,
                "Couldn't read the JSON. Check the brackets and quotes, and write times like 2025-01-01T00:15."));
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiError> missingParameter(MissingServletRequestParameterException ex) {
        return respond(HttpStatus.BAD_REQUEST, ApiError.of(400, "Add '" + ex.getParameterName() + "' to the address."));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> typeMismatch(MethodArgumentTypeMismatchException ex) {
        return respond(HttpStatus.BAD_REQUEST,
                ApiError.of(400, "'" + ex.getValue() + "' isn't a valid " + ex.getName() + "."));
    }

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
