package com.mehmetyildiz.dutypharmacy.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class ProvinceSeedBootstrapper {

    private static final Logger log = LoggerFactory.getLogger(ProvinceSeedBootstrapper.class);

    private final ProvinceSeedService provinceSeedService;

    public ProvinceSeedBootstrapper(ProvinceSeedService provinceSeedService) {
        this.provinceSeedService = provinceSeedService;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void seedProvincesOnStartup() {
        log.info("Seeding province reference data");
        provinceSeedService.synchronizeProvinces();
    }
}
