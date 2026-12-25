package com.mehmetyildiz.dutypharmacy.service;

import com.mehmetyildiz.dutypharmacy.dto.ApiMetricsSnapshot;
import com.mehmetyildiz.dutypharmacy.repository.CollectorScraperApiTokenRepository;
import com.mehmetyildiz.dutypharmacy.repository.DutyPharmacyRepository;
import com.mehmetyildiz.dutypharmacy.repository.ProvinceRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.DistributionSummary;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.Meter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;

@Service
public class ApiMetricsService {

    private static final ZoneId TURKEY_ZONE = ZoneId.of("Europe/Istanbul");

    private final Instant startedAt = Instant.now();
    private final MeterRegistry meterRegistry;
    private final DutyPharmacyRepository dutyPharmacyRepository;
    private final ProvinceRepository provinceRepository;
    private final CollectorScraperApiTokenRepository tokenRepository;

    public ApiMetricsService(MeterRegistry meterRegistry,
                             DutyPharmacyRepository dutyPharmacyRepository,
                             ProvinceRepository provinceRepository,
                             CollectorScraperApiTokenRepository tokenRepository) {
        this.meterRegistry = meterRegistry;
        this.dutyPharmacyRepository = dutyPharmacyRepository;
        this.provinceRepository = provinceRepository;
        this.tokenRepository = tokenRepository;
    }

    @PostConstruct
    public void bindDatabaseGauges() {
        Gauge.builder("duty_pharmacy.records.total", this,
                        metrics -> metrics.safeCount(metrics.dutyPharmacyRepository::count))
                .description("Total duty pharmacy records in the API database")
                .baseUnit("records")
                .register(meterRegistry);
        Gauge.builder("duty_pharmacy.records.current", this, ApiMetricsService::currentPharmacyCount)
                .description("Duty pharmacy records created today in Europe/Istanbul")
                .baseUnit("records")
                .register(meterRegistry);
        Gauge.builder("duty_pharmacy.records.stale", this, ApiMetricsService::stalePharmacyCount)
                .description("Duty pharmacy records older than today in Europe/Istanbul")
                .baseUnit("records")
                .register(meterRegistry);
        Gauge.builder("duty_pharmacy.records.with_coordinates", this,
                        metrics -> metrics.safeCount(
                                metrics.dutyPharmacyRepository::countByLatitudeIsNotNullAndLongitudeIsNotNull))
                .description("Duty pharmacy records that have latitude and longitude")
                .baseUnit("records")
                .register(meterRegistry);
        Gauge.builder("duty_pharmacy.provinces.active", this,
                        metrics -> metrics.safeCount(metrics.provinceRepository::countByActiveTrue))
                .description("Active province records")
                .baseUnit("provinces")
                .register(meterRegistry);
        Gauge.builder("duty_pharmacy.provinces.current", this, ApiMetricsService::currentProvinceCount)
                .description("Province IDs with current duty pharmacy records")
                .baseUnit("provinces")
                .register(meterRegistry);
        Gauge.builder("duty_pharmacy.provinces.stale", this, ApiMetricsService::staleProvinceCount)
                .description("Province IDs with stale duty pharmacy records")
                .baseUnit("provinces")
                .register(meterRegistry);
        Gauge.builder("duty_pharmacy.collector.scraper_api_tokens.active", this,
                        metrics -> metrics.safeCount(metrics.tokenRepository::countByActiveTrue))
                .description("Active ScraperAPI tokens configured in the API-owned collector token pool")
                .baseUnit("tokens")
                .register(meterRegistry);
    }

    public void recordResponseItems(String endpoint, int itemCount) {
        DistributionSummary.builder("api.response.items")
                .description("Number of items returned by selected API endpoints")
                .baseUnit("items")
                .tag("endpoint", endpoint)
                .register(meterRegistry)
                .record(Math.max(0, itemCount));
    }

    public void recordOutdatedResponse(int provinceCount, long pharmacyCount) {
        DistributionSummary.builder("api.outdated.provinces")
                .description("Number of stale province IDs returned by the outdated endpoint")
                .baseUnit("provinces")
                .tag("endpoint", "getoutdatedpharmacies")
                .register(meterRegistry)
                .record(Math.max(0, provinceCount));
        DistributionSummary.builder("api.outdated.records")
                .description("Number of stale pharmacy records represented by the outdated endpoint")
                .baseUnit("records")
                .tag("endpoint", "getoutdatedpharmacies")
                .register(meterRegistry)
                .record(Math.max(0L, pharmacyCount));
    }

    public void recordNearestDutyPharmacy(double distanceKilometers) {
        DistributionSummary.builder("api.nearest.distance")
                .description("Straight-line distance returned by nearest-duty-pharmacy endpoint")
                .baseUnit("kilometers")
                .tag("endpoint", "getnearestdutypharmacies")
                .register(meterRegistry)
                .record(Math.max(0.0, distanceKilometers));
    }

    public void recordCollectorConfigResponse(int workerCount) {
        DistributionSummary.builder("api.collector.config.workers")
                .description("Number of generated collector workers returned by the config endpoint")
                .baseUnit("workers")
                .tag("endpoint", "collector_config")
                .register(meterRegistry)
                .record(Math.max(0, workerCount));
    }

    public void recordCollectorReplace(Integer provinceId, int pharmacyCount) {
        String provinceIdTag = provinceId == null ? "unknown" : provinceId.toString();
        Counter.builder("api.collector.replace.requests")
                .description("Collector replace requests accepted by the API")
                .tag("endpoint", "collector_replace")
                .tag("province_id", provinceIdTag)
                .register(meterRegistry)
                .increment();
        DistributionSummary.builder("api.collector.replace.pharmacies")
                .description("Number of duty pharmacy rows submitted by collector replace requests")
                .baseUnit("records")
                .tag("endpoint", "collector_replace")
                .tag("province_id", provinceIdTag)
                .register(meterRegistry)
                .record(Math.max(0, pharmacyCount));
    }

    public ApiMetricsSnapshot snapshot() {
        LocalDateTime cutoff = todayAtMidnight();
        long totalPharmacies = dutyPharmacyRepository.count();
        long currentPharmacies = dutyPharmacyRepository.countByCreationDateGreaterThanEqual(cutoff);
        long stalePharmacies = dutyPharmacyRepository.countByCreationDateBefore(cutoff);
        long pharmaciesWithCoordinates = dutyPharmacyRepository.countByLatitudeIsNotNullAndLongitudeIsNotNull();
        long activeProvinces = provinceRepository.countByActiveTrue();
        long currentProvinces = dutyPharmacyRepository.countDistinctCurrentProvinceIds(cutoff);
        long staleProvinces = dutyPharmacyRepository.countDistinctStaleProvinceIds(cutoff);
        long activeTokens = tokenRepository.countByActiveTrue();

        return new ApiMetricsSnapshot(
                Instant.now(),
                Duration.between(startedAt, Instant.now()).toSeconds(),
                new ApiMetricsSnapshot.DataMetrics(
                        totalPharmacies,
                        currentPharmacies,
                        stalePharmacies,
                        pharmaciesWithCoordinates,
                        activeProvinces,
                        currentProvinces,
                        staleProvinces),
                new ApiMetricsSnapshot.CollectorMetrics(activeTokens),
                httpRequestMetrics(),
                distributionMetrics(),
                counterMetrics());
    }

    private List<ApiMetricsSnapshot.HttpRequestMetric> httpRequestMetrics() {
        return meterRegistry.getMeters().stream()
                .filter(meter -> "api.http.server.requests".equals(meter.getId().getName()))
                .filter(Timer.class::isInstance)
                .map(Timer.class::cast)
                .map(timer -> new ApiMetricsSnapshot.HttpRequestMetric(
                        tag(timer.getId(), "method"),
                        tag(timer.getId(), "path"),
                        tag(timer.getId(), "status"),
                        tag(timer.getId(), "outcome"),
                        timer.count(),
                        round(timer.totalTime(TimeUnit.MILLISECONDS)),
                        round(timer.mean(TimeUnit.MILLISECONDS)),
                        round(timer.max(TimeUnit.MILLISECONDS))))
                .sorted(Comparator.comparingLong(ApiMetricsSnapshot.HttpRequestMetric::count).reversed()
                        .thenComparing(ApiMetricsSnapshot.HttpRequestMetric::path)
                        .thenComparing(ApiMetricsSnapshot.HttpRequestMetric::status))
                .toList();
    }

    private List<ApiMetricsSnapshot.DistributionMetric> distributionMetrics() {
        return meterRegistry.getMeters().stream()
                .filter(meter -> meter.getId().getName().startsWith("api."))
                .filter(DistributionSummary.class::isInstance)
                .map(DistributionSummary.class::cast)
                .map(summary -> new ApiMetricsSnapshot.DistributionMetric(
                        summary.getId().getName(),
                        tag(summary.getId(), "endpoint"),
                        tag(summary.getId(), "province_id"),
                        summary.count(),
                        round(summary.totalAmount()),
                        round(summary.mean()),
                        round(summary.max())))
                .sorted(Comparator.comparing(ApiMetricsSnapshot.DistributionMetric::name)
                        .thenComparing(ApiMetricsSnapshot.DistributionMetric::endpoint)
                        .thenComparing(ApiMetricsSnapshot.DistributionMetric::provinceId))
                .toList();
    }

    private List<ApiMetricsSnapshot.CounterMetric> counterMetrics() {
        return meterRegistry.getMeters().stream()
                .filter(meter -> meter.getId().getName().startsWith("api."))
                .filter(Counter.class::isInstance)
                .map(Counter.class::cast)
                .map(counter -> new ApiMetricsSnapshot.CounterMetric(
                        counter.getId().getName(),
                        tag(counter.getId(), "endpoint"),
                        tag(counter.getId(), "province_id"),
                        tag(counter.getId(), "path"),
                        tag(counter.getId(), "status"),
                        round(counter.count())))
                .sorted(Comparator.comparing(ApiMetricsSnapshot.CounterMetric::name)
                        .thenComparing(ApiMetricsSnapshot.CounterMetric::endpoint)
                        .thenComparing(ApiMetricsSnapshot.CounterMetric::path)
                        .thenComparing(ApiMetricsSnapshot.CounterMetric::status))
                .toList();
    }

    private double currentPharmacyCount() {
        return safeCount(() -> dutyPharmacyRepository.countByCreationDateGreaterThanEqual(todayAtMidnight()));
    }

    private double stalePharmacyCount() {
        return safeCount(() -> dutyPharmacyRepository.countByCreationDateBefore(todayAtMidnight()));
    }

    private double currentProvinceCount() {
        return safeCount(() -> dutyPharmacyRepository.countDistinctCurrentProvinceIds(todayAtMidnight()));
    }

    private double staleProvinceCount() {
        return safeCount(() -> dutyPharmacyRepository.countDistinctStaleProvinceIds(todayAtMidnight()));
    }

    private double safeCount(LongSupplier supplier) {
        try {
            return supplier.getAsLong();
        } catch (Exception exception) {
            return Double.NaN;
        }
    }

    private LocalDateTime todayAtMidnight() {
        return LocalDate.now(TURKEY_ZONE).atStartOfDay();
    }

    private String tag(Meter.Id id, String name) {
        String value = id.getTag(name);
        return value == null ? "" : value;
    }

    private double round(double value) {
        if (!Double.isFinite(value)) {
            return value;
        }

        return Math.round(value * 1000.0) / 1000.0;
    }
}
