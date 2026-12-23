package com.bankcore.dto.response;

import java.time.Instant;

public record ExceptionResponse(
        Instant timestamp,
        int statusCode,
        String error,
        String message,
        String path
) {
}
