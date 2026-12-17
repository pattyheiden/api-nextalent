package com.nextalent.common;

import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ApiError> handleApiException(ApiException ex) {
        return ResponseEntity.status(ex.getStatus())
                .body(ApiError.of(ex.getCode(), ex.getMessage(), ex.getDetails()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, Object> fields = new LinkedHashMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            fields.put(error.getField(), error.getDefaultMessage());
        }
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiError.of("VALIDATION_ERROR", "Invalid request payload", fields));
    }

    @ExceptionHandler({
            HttpMessageNotReadableException.class,
            HttpMediaTypeNotSupportedException.class,
            MissingServletRequestParameterException.class,
            MethodArgumentTypeMismatchException.class
    })
    public ResponseEntity<ApiError> handleMalformedRequest(Exception ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ApiError.of("VALIDATION_ERROR", "Malformed request or unknown field"));
    }

    @ExceptionHandler({
            DataIntegrityViolationException.class,
            ObjectOptimisticLockingFailureException.class
    })
    public ResponseEntity<ApiError> handleDatabaseConflict(Exception ex) {
        Throwable root = org.springframework.core.NestedExceptionUtils.getMostSpecificCause(ex);
        String message = root == null || root.getMessage() == null ? "" : root.getMessage().toLowerCase(java.util.Locale.ROOT);
        if (message.contains("uq_user_lower_email") || message.contains("uq_participant_lower_email") || message.contains("users_email_key") || message.contains("participants_email_key"))
            return ResponseEntity.status(HttpStatus.CONFLICT).body(ApiError.of("INVALID_STATE", "Email is already in use", Map.of("reason", "EMAIL_IN_USE")));
        if (message.contains("uq_vacancy_number"))
            return ResponseEntity.status(HttpStatus.CONFLICT).body(ApiError.of("INVALID_STATE", "Vacancy number is already in use", Map.of("reason", "VACANCY_NUMBER_IN_USE")));
        if (message.contains("uq_process_stage_lower_name"))
            return ResponseEntity.status(HttpStatus.CONFLICT).body(ApiError.of("DUPLICATED", "Stage name already exists"));
        if (message.contains("uq_active_reservation_participant"))
            return ResponseEntity.status(HttpStatus.CONFLICT).body(ApiError.of("RESERVATION_CONFLICT", "Participant already has an active process", Map.of("reason", "PARTICIPANT_RESERVED")));
        if (message.contains("uq_interest_pair"))
            return ResponseEntity.status(HttpStatus.CONFLICT).body(ApiError.of("RESERVATION_CONFLICT", "Interest already exists"));
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ApiError.of("RESERVATION_CONFLICT", "Conflicting reservation or duplicate record"));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiError> handleAccessDenied(AccessDeniedException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(ApiError.of("FORBIDDEN", "Insufficient permissions"));
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiError> handleNoResource(NoResourceFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ApiError.of("NOT_FOUND", "Endpoint not found"));
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiError> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex) {
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED)
                .body(ApiError.of("METHOD_NOT_ALLOWED", "Method not allowed"));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleUnexpected(Exception ex) {
        log.error("Unexpected server error", ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiError.of("INTERNAL_ERROR", "Unexpected server error"));
    }
}
