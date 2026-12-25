package com.mehmetyildiz.dutypharmacy.controller;

import com.mehmetyildiz.dutypharmacy.dto.ApiMetricsSnapshot;
import com.mehmetyildiz.dutypharmacy.service.ApiMetricsService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping({"/Metrics", "/metrics"})
public class ApiMetricsController {

    private final ApiMetricsService apiMetricsService;

    public ApiMetricsController(ApiMetricsService apiMetricsService) {
        this.apiMetricsService = apiMetricsService;
    }

    @GetMapping({"/Api", "/api"})
    public ResponseEntity<ApiMetricsSnapshot> apiMetrics() {
        return ResponseEntity.ok(apiMetricsService.snapshot());
    }
}
