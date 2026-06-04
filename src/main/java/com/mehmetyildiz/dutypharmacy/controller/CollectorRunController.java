package com.mehmetyildiz.dutypharmacy.controller;

import com.mehmetyildiz.dutypharmacy.service.CollectorCoordinator;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping({"/Collector", "/collector"})
public class CollectorRunController {

    private final CollectorCoordinator collectorCoordinator;

    public CollectorRunController(CollectorCoordinator collectorCoordinator) {
        this.collectorCoordinator = collectorCoordinator;
    }

    @GetMapping({"/Run", "/run"})
    public ResponseEntity<Map<String, Object>> run() {
        collectorCoordinator.runCollection("manual");

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("status", "ok");
        response.put("trigger", "manual");
        return ResponseEntity.ok(response);
    }
}
