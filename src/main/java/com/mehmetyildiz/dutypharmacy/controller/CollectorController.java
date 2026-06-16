package com.mehmetyildiz.dutypharmacy.controller;

import com.mehmetyildiz.dutypharmacy.config.CollectorConfigurationProperties;
import com.mehmetyildiz.dutypharmacy.config.CollectorWorkerConfigurationParser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
public class CollectorController {

    private final CollectorConfigurationProperties properties;
    private final CollectorWorkerConfigurationParser parser;

    public CollectorController(CollectorConfigurationProperties properties,
                               CollectorWorkerConfigurationParser parser) {
        this.properties = properties;
        this.parser = parser;
    }

    @GetMapping("/")
    public Map<String, Object> root() {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("cron", properties.getCron());
        response.put("zone", properties.getZone());
        response.put("runOnStartup", properties.isRunOnStartup());
        response.put("scraperApiEnabled", properties.isScraperApiEnabled());
        response.put("sleepEnabled", properties.isSleepEnabled());
        response.put("sleepInterval", properties.getSleepInterval().toString());
        response.put("workersJsonFile", properties.getWorkersJsonFile());
        response.put("activeWorkerCount", parser.parseActiveWorkers(properties.getWorkersJson(), properties.getWorkersJsonFile()).size());
        return response;
    }
}
