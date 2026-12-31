package com.catalyst.gateway;

import java.time.Instant;
import java.util.List;

import org.springframework.http.HttpStatus;

/** The error body that docs/CONTRACT.md requires from every API. */
public record ApiError(String timestamp, int status, String code, String message, List<FieldError> fieldErrors) {

    public record FieldError(String field, String message) {
    }

    static ApiError of(HttpStatus status, String message) {
        return new ApiError(Instant.now().toString(), status.value(), status.name(), message, List.of());
    }
}
