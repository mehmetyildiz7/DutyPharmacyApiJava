package com.mehmetyildiz.dutypharmacy.dto;

import java.time.Instant;
import java.util.List;

public record ApiMetricsSnapshot(
        Instant generatedAt,
        long uptimeSeconds,
        DataMetrics data,
        CollectorMetrics collector,
        List<HttpRequestMetric> httpRequests,
        List<DistributionMetric> distributions,
        List<CounterMetric> counters
) {

    public record DataMetrics(
            long totalPharmacies,
            long currentPharmacies,
            long stalePharmacies,
            long pharmaciesWithCoordinates,
            long activeProvinces,
            long currentProvinces,
            long staleProvinces
    ) {
    }

    public record CollectorMetrics(
            long activeScraperApiTokens
    ) {
    }

    public record HttpRequestMetric(
            String method,
            String path,
            String status,
            String outcome,
            long count,
            double totalTimeMs,
            double meanTimeMs,
            double maxTimeMs
    ) {
    }

    public record DistributionMetric(
            String name,
            String endpoint,
            String provinceId,
            long count,
            double total,
            double mean,
            double max
    ) {
    }

    public record CounterMetric(
            String name,
            String endpoint,
            String provinceId,
            String path,
            String status,
            double count
    ) {
    }
}
