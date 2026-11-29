package com.financas.exception;

public record FieldErrorResponse(
        String field,
        String message
) {
}
