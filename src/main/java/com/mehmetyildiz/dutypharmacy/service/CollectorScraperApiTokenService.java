package com.mehmetyildiz.dutypharmacy.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.mehmetyildiz.dutypharmacy.config.CollectorApiConfigurationProperties;
import com.mehmetyildiz.dutypharmacy.entity.CollectorScraperApiToken;
import com.mehmetyildiz.dutypharmacy.repository.CollectorScraperApiTokenRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class CollectorScraperApiTokenService {

    private static final int WORKER_PROVINCE_START = 1;
    private static final int WORKER_PROVINCE_END = 81;

    private final CollectorApiConfigurationProperties properties;
    private final CollectorScraperApiTokenRepository tokenRepository;
    private final ObjectMapper objectMapper;

    public CollectorScraperApiTokenService(
            CollectorApiConfigurationProperties properties,
            CollectorScraperApiTokenRepository tokenRepository,
            ObjectMapper objectMapper) {
        this.properties = properties;
        this.tokenRepository = tokenRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public int importConfiguredWorkerTokens() throws IOException {
        Set<String> configuredTokens = extractTokens(readConfiguredWorkersJson());
        int changedCount = 0;

        for (String tokenValue : configuredTokens) {
            CollectorScraperApiToken token = tokenRepository.findByTokenValue(tokenValue)
                    .orElseGet(CollectorScraperApiToken::new);

            boolean changed = false;
            if (token.getTokenValue() == null) {
                token.setTokenValue(tokenValue);
                changed = true;
            }
            if (!token.isActive()) {
                token.setActive(true);
                changed = true;
            }

            if (changed) {
                tokenRepository.save(token);
                changedCount++;
            }
        }

        return changedCount;
    }

    @Transactional(readOnly = true)
    public long countActiveTokens() {
        return tokenRepository.countByActiveTrue();
    }

    @Transactional(readOnly = true)
    public List<String> findActiveTokenValues() {
        return tokenRepository.findByActiveTrueOrderByIdAsc().stream()
                .map(CollectorScraperApiToken::getTokenValue)
                .filter(token -> token != null && !token.isBlank())
                .distinct()
                .toList();
    }

    @Transactional(readOnly = true)
    public JsonNode buildWorkersJsonFromDatabaseOrFallback() throws IOException {
        List<String> activeTokens = findActiveTokenValues();
        if (activeTokens.isEmpty()) {
            return readConfiguredWorkersJson();
        }

        ArrayNode workers = objectMapper.createArrayNode();
        ObjectNode worker = workers.addObject();
        worker.put("provinceStart", WORKER_PROVINCE_START);
        worker.put("provinceEnd", WORKER_PROVINCE_END);
        worker.put("active", true);

        ArrayNode tokenList = worker.putArray("scraperApiTokenList");
        activeTokens.forEach(tokenList::add);
        return workers;
    }

    private JsonNode readConfiguredWorkersJson() throws IOException {
        String workersJson = properties.getWorkersJson();
        String workersJsonFile = properties.getWorkersJsonFile();
        if (workersJsonFile != null && !workersJsonFile.isBlank()) {
            workersJson = Files.readString(Path.of(workersJsonFile), StandardCharsets.UTF_8);
        }

        JsonNode workers = objectMapper.readTree(workersJson == null || workersJson.isBlank() ? "[]" : workersJson);
        if (!workers.isArray()) {
            throw new IOException("collector workers config must be a JSON array");
        }

        return workers;
    }

    private Set<String> extractTokens(JsonNode workers) {
        Set<String> tokens = new LinkedHashSet<>();
        for (JsonNode worker : workers) {
            collectTokens(worker.get("scraperApiTokenList"), tokens);
            collectTokens(worker.get("ScraperApiTokenList"), tokens);
        }

        return tokens;
    }

    private void collectTokens(JsonNode tokenList, Set<String> tokens) {
        if (tokenList == null || !tokenList.isArray()) {
            return;
        }

        for (JsonNode token : tokenList) {
            if (token.isTextual() && !token.asText().isBlank()) {
                tokens.add(token.asText().trim());
            }
        }
    }
}
