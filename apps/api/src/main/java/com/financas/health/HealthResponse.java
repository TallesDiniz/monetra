package com.financas.health;

import java.time.OffsetDateTime;

public record HealthResponse(
        String status,
        String service,
        String timezone,
        OffsetDateTime timestamp
) {
}
