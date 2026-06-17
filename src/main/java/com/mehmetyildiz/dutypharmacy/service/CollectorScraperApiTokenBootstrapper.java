package com.mehmetyildiz.dutypharmacy.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class CollectorScraperApiTokenBootstrapper {

    private static final Logger log = LoggerFactory.getLogger(CollectorScraperApiTokenBootstrapper.class);

    private final CollectorScraperApiTokenService tokenService;

    public CollectorScraperApiTokenBootstrapper(CollectorScraperApiTokenService tokenService) {
        this.tokenService = tokenService;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void importConfiguredTokensOnStartup() {
        try {
            int changedCount = tokenService.importConfiguredWorkerTokens();
            log.info(
                    "Collector ScraperAPI token store ready with {} active token(s); imported or reactivated {} token(s)",
                    tokenService.countActiveTokens(),
                    changedCount);
        } catch (Exception exception) {
            log.warn("Collector ScraperAPI token import skipped after configuration parse failure", exception);
        }
    }
}
