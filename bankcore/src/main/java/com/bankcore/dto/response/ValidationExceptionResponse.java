package com.bankcore.dto.response;

import java.time.Instant;
import java.util.Map;

public record ValidationExceptionResponse(
        Instant timestamp,
        int statusCode,
        String error,
        String message,
        String path,
        Map<String,String> fieldErrors
) {
}
