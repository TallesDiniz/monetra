package com.financas.config;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class TimeZoneConfig {

    public static final ZoneId APP_ZONE_ID = ZoneId.of("America/Sao_Paulo");

    @Bean
    public Clock appClock() {
        return Clock.system(APP_ZONE_ID);
    }
}
