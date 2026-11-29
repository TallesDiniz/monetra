package com.financas.health;

import com.financas.config.TimeZoneConfig;
import java.time.Clock;
import java.time.OffsetDateTime;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/health")
public class HealthController {

    private final Clock clock;

    public HealthController(Clock clock) {
        this.clock = clock;
    }

    @GetMapping
    public HealthResponse health() {
        return new HealthResponse(
                "UP",
                "financas-api",
                TimeZoneConfig.APP_ZONE_ID.getId(),
                OffsetDateTime.now(clock)
        );
    }
}
