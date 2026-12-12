package com.financas.analytics;

import com.financas.security.AuthenticatedUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/analytics")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/summary")
    public HomeSummaryResponse getHomeSummary(
            @AuthenticationPrincipal AuthenticatedUser authUser,
            @RequestParam(name = "period", defaultValue = "MONTH") AnalyticsPeriod period,
            @RequestParam(name = "year") int year,
            @RequestParam(name = "month", required = false) Integer month) {
        return analyticsService.getHomeSummary(authUser.userId(), period, year, month);
    }
}
