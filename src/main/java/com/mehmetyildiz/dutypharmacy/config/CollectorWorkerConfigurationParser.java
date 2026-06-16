package com.mehmetyildiz.dutypharmacy.config;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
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

    public List<CollectorWorkerDefinition> parse(String workersJson, String workersJsonFile) {
        String configuredJson = readWorkersJsonFile(workersJsonFile);
        if (configuredJson != null && !configuredJson.isBlank()) {
            return parse(configuredJson);
        }

        return parse(workersJson);
    }

    public List<CollectorWorkerDefinition> parseActiveWorkers(String workersJson, String workersJsonFile) {
        return parse(workersJson, workersJsonFile).stream()
                .filter(CollectorWorkerDefinition::isActive)
                .sorted(Comparator.comparingInt(CollectorWorkerDefinition::getProvinceStart))
                .toList();
    }

    private String readWorkersJsonFile(String workersJsonFile) {
        if (workersJsonFile == null || workersJsonFile.isBlank()) {
            return null;
        }

        try {
            return Files.readString(Path.of(workersJsonFile), StandardCharsets.UTF_8);
        } catch (Exception exception) {
            throw new IllegalStateException("Failed to read collector.workers-json-file: " + workersJsonFile, exception);
        }
    }
}
