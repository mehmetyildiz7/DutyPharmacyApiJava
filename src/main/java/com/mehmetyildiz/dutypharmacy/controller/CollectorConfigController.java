package com.mehmetyildiz.dutypharmacy.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.mehmetyildiz.dutypharmacy.config.MobileAppConfigurationProperties;
import com.mehmetyildiz.dutypharmacy.dto.CollectorConfigResponse;
import com.mehmetyildiz.dutypharmacy.service.ApiMetricsService;
import com.mehmetyildiz.dutypharmacy.service.CollectorApiAuthorizationService;
import com.mehmetyildiz.dutypharmacy.service.CollectorScraperApiTokenService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;

@RestController
@RequestMapping({"/Collector", "/collector"})
public class CollectorConfigController {

    private final MobileAppConfigurationProperties mobileAppConfigurationProperties;
    private final CollectorApiAuthorizationService authorizationService;
    private final CollectorScraperApiTokenService tokenService;
    private final ApiMetricsService apiMetricsService;

    public CollectorConfigController(
            MobileAppConfigurationProperties mobileAppConfigurationProperties,
            CollectorApiAuthorizationService authorizationService,
            CollectorScraperApiTokenService tokenService,
            ApiMetricsService apiMetricsService) {
        this.mobileAppConfigurationProperties = mobileAppConfigurationProperties;
        this.authorizationService = authorizationService;
        this.tokenService = tokenService;
        this.apiMetricsService = apiMetricsService;
    }

    @GetMapping({"/Config", "/config"})
    public ResponseEntity<CollectorConfigResponse> config(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestHeader(value = "X-Collector-Config-Token", required = false) String legacyToken) {
        if (!authorizationService.isAuthorized(authorization, legacyToken)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        try {
            JsonNode workers = tokenService.buildWorkersJsonFromDatabaseOrFallback();
            apiMetricsService.recordCollectorConfigResponse(workers.isArray() ? workers.size() : 0);
            return ResponseEntity.ok(new CollectorConfigResponse(
                    mobileAppConfigurationProperties.isCollectorEnabled(),
                    mobileAppConfigurationProperties.isCollectorRunOnStartup(),
                    mobileAppConfigurationProperties.isCollectorScraperApiEnabled(),
                    mobileAppConfigurationProperties.isCollectorSleepEnabled(),
                    mobileAppConfigurationProperties.getCollectorSleepInterval().toString(),
                    workers
            ));
        } catch (IOException exception) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
}
