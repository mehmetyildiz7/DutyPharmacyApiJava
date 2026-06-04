package com.mehmetyildiz.dutypharmacy.config;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;

@Component
public class CollectorWorkerConfigurationParser {

    private final ObjectMapper objectMapper;

    public CollectorWorkerConfigurationParser(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public List<CollectorWorkerDefinition> parse(String workersJson) {
        if (workersJson == null || workersJson.isBlank()) {
            return List.of();
        }

        try {
            return objectMapper.readValue(workersJson, new TypeReference<>() {
            });
        } catch (Exception exception) {
            throw new IllegalStateException("Failed to parse collector.workers-json", exception);
        }
    }

    public List<CollectorWorkerDefinition> parseActiveWorkers(String workersJson) {
        return parse(workersJson).stream()
                .filter(CollectorWorkerDefinition::isActive)
                .sorted(Comparator.comparingInt(CollectorWorkerDefinition::getProvinceStart))
                .toList();
    }
}
