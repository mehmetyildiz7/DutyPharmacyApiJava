package com.mehmetyildiz.dutypharmacy.service;

import com.mehmetyildiz.dutypharmacy.config.CollectorConfigurationProperties;
import com.mehmetyildiz.dutypharmacy.config.CollectorWorkerConfigurationParser;
import com.mehmetyildiz.dutypharmacy.config.CollectorWorkerDefinition;
import com.mehmetyildiz.dutypharmacy.entity.DutyPharmacy;
import com.mehmetyildiz.dutypharmacy.entity.Province;
import com.mehmetyildiz.dutypharmacy.exception.ScraperApiTokensReachedLimitException;
import com.mehmetyildiz.dutypharmacy.scraper.ProvinceScraper;
import com.mehmetyildiz.dutypharmacy.scraper.ScraperSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.ArrayList;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

@Component
public class CollectorCoordinator {

    private static final Logger log = LoggerFactory.getLogger(CollectorCoordinator.class);

    private final CollectorConfigurationProperties properties;
    private final CollectorWorkerConfigurationParser workerParser;
    private final ProvinceSeedService provinceSeedService;
    private final ProvinceService provinceService;
    private final ProvinceScraper provinceScraper;
    private final DutyPharmacyService dutyPharmacyService;
    private final AtomicBoolean running = new AtomicBoolean(false);

    public CollectorCoordinator(CollectorConfigurationProperties properties,
                                CollectorWorkerConfigurationParser workerParser,
                                ProvinceSeedService provinceSeedService,
                                ProvinceService provinceService,
                                ProvinceScraper provinceScraper,
                                DutyPharmacyService dutyPharmacyService) {
        this.properties = properties;
        this.workerParser = workerParser;
        this.provinceSeedService = provinceSeedService;
        this.provinceService = provinceService;
        this.provinceScraper = provinceScraper;
        this.dutyPharmacyService = dutyPharmacyService;
    }

    @Scheduled(cron = "${collector.cron}", zone = "${collector.zone}")
    public void runOnSchedule() {
        runCollection("schedule");
    }

    @EventListener(ApplicationReadyEvent.class)
    public void runOnStartup() {
        if (properties.isRunOnStartup()) {
            Thread startupThread = new Thread(() -> runCollection("startup"), "collector-startup");
            startupThread.setDaemon(true);
            startupThread.start();
        }
    }

    public void runCollection(String trigger) {
        if (!running.compareAndSet(false, true)) {
            log.info("Skipping {} collection because another collection is already running", trigger);
            return;
        }

        try {
            provinceSeedService.synchronizeProvinces();
            List<CollectorWorkerDefinition> activeWorkers = workerParser.parseActiveWorkers(
                    properties.getWorkersJson(),
                    properties.getWorkersJsonFile());
            if (activeWorkers.isEmpty()) {
                log.info("No active collector workers are configured");
                return;
            }

            log.info("Starting {} collection with {} active worker(s)", trigger, activeWorkers.size());
            ExecutorService executor = Executors.newFixedThreadPool(activeWorkers.size());
            try {
                List<CompletableFuture<Void>> futures = new ArrayList<>();
                for (int index = 0; index < activeWorkers.size(); index++) {
                    CollectorWorkerDefinition worker = activeWorkers.get(index);
                    int workerIndex = index;
                    futures.add(CompletableFuture.runAsync(() -> {
                        sleepBeforeWorker(workerIndex);
                        runWorker(worker);
                    }, executor));
                }
                CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new)).join();
            } finally {
                executor.shutdown();
                executor.awaitTermination(1, TimeUnit.MINUTES);
            }

            log.info("Finished {} collection", trigger);
        } catch (Exception exception) {
            log.error("Collector run failed", exception);
        } finally {
            running.set(false);
        }
    }

    private void runWorker(CollectorWorkerDefinition worker) {
        List<Province> provinces = provinceService.findActiveProvincesInRange(
                worker.getProvinceStart(),
                worker.getProvinceEnd());

        ScraperSession scraperSession = new ScraperSession(
                properties.isScraperApiEnabled(),
                worker.getScraperApiTokenList());

        for (Province province : provinces) {
            try {
                List<DutyPharmacy> dutyPharmacies = provinceScraper.scrapeDutyPharmacies(province, scraperSession);
                if (!dutyPharmacies.isEmpty()) {
                    dutyPharmacyService.replaceRange(province.getId(), dutyPharmacies);
                    log.info("Updated {} duty pharmacies for province {}", dutyPharmacies.size(), province.getName());
                }
            } catch (ScraperApiTokensReachedLimitException exception) {
                log.error(
                        "ScraperAPI token pool exhausted for worker range {}-{}",
                        worker.getProvinceStart(),
                        worker.getProvinceEnd(),
                        exception);
                return;
            } catch (Exception exception) {
                log.warn("Failed to collect province {}", province.getName(), exception);
            }

            sleepIfEnabled();
        }
    }

    private void sleepIfEnabled() {
        if (!properties.isSleepEnabled()) {
            return;
        }

        try {
            Thread.sleep(properties.getSleepInterval().toMillis());
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }

    private void sleepBeforeWorker(int workerIndex) {
        if (workerIndex <= 0) {
            return;
        }

        try {
            Thread.sleep(workerIndex * 1500L);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }
}
