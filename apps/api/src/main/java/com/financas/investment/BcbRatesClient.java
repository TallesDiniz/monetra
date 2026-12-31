package com.financas.investment;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Fetches official Selic (series 432) and CDI (series 4389) annual rates from
 * Banco Central do Brasil (SGS public API, 100% free) with a 6-hour in-memory cache
 * and graceful fallback when offline or in tests.
 */
@Component
public class BcbRatesClient {

    private static final String SELIC_URL =
            "https://api.bcb.gov.br/dados/serie/bcdata.sgs.432/dados/ultimos/1?formato=json";
    private static final String CDI_URL =
            "https://api.bcb.gov.br/dados/serie/bcdata.sgs.4389/dados/ultimos/1?formato=json";
    private static final Duration CACHE_TTL = Duration.ofHours(6);

    private final ObjectMapper objectMapper;
    private final boolean enabled;
    private final HttpClient httpClient;

    private volatile MarketRatesResponse cachedRates;
    private volatile Instant cachedAt;

    public BcbRatesClient(
            ObjectMapper objectMapper,
            @Value("${app.market-rates.bcb-enabled:true}") boolean enabled) {
        this.objectMapper = objectMapper;
        this.enabled = enabled;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(2))
                .build();
    }

    public MarketRatesResponse getCurrentRates() {
        if (!enabled) {
            return null;
        }
        MarketRatesResponse current = cachedRates;
        Instant lastFetched = cachedAt;
        if (current != null && lastFetched != null && Duration.between(lastFetched, Instant.now()).compareTo(CACHE_TTL) < 0) {
            return current;
        }

        RatePoint selic = fetchLatestPoint(SELIC_URL);
        RatePoint cdi = fetchLatestPoint(CDI_URL);
        if (selic == null && cdi == null) {
            return current;
        }

        String selicVal = selic != null ? selic.value() : null;
        String cdiVal = cdi != null ? cdi.value() : null;
        String refDate = cdi != null && cdi.date() != null
                ? cdi.date()
                : (selic != null ? selic.date() : null);

        MarketRatesResponse fresh = new MarketRatesResponse(selicVal, cdiVal, refDate, "Banco Central (SGS)");
        this.cachedRates = fresh;
        this.cachedAt = Instant.now();
        return fresh;
    }

    private RatePoint fetchLatestPoint(String url) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(3))
                    .header("Accept", "application/json")
                    .GET()
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                return null;
            }
            JsonNode root = objectMapper.readTree(response.body());
            if (root.isArray() && !root.isEmpty()) {
                JsonNode first = root.get(0);
                JsonNode val = first.get("valor");
                JsonNode date = first.get("data");
                if (val != null && !val.asText().isBlank()) {
                    String dateStr = (date != null && !date.asText().isBlank()) ? date.asText().trim() : null;
                    return new RatePoint(val.asText().trim(), dateStr);
                }
            }
            return null;
        } catch (Exception ex) {
            return null;
        }
    }

    private record RatePoint(String value, String date) {
    }
}
