package com.mehmetyildiz.dutypharmacy.service;

import com.mehmetyildiz.dutypharmacy.config.CollectorApiConfigurationProperties;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@Service
public class CollectorApiAuthorizationService {

    private final CollectorApiConfigurationProperties properties;

    public CollectorApiAuthorizationService(CollectorApiConfigurationProperties properties) {
        this.properties = properties;
    }

    public boolean isAuthorized(String authorization, String legacyToken) {
        String configuredToken = properties.getAuthToken();
        if (configuredToken == null || configuredToken.isBlank()) {
            return false;
        }

        String candidate = "";
        if (authorization != null && authorization.regionMatches(true, 0, "Bearer ", 0, 7)) {
            candidate = authorization.substring(7).trim();
        } else if (legacyToken != null) {
            candidate = legacyToken.trim();
        }

        if (candidate.isBlank()) {
            return false;
        }

        return MessageDigest.isEqual(
                configuredToken.getBytes(StandardCharsets.UTF_8),
                candidate.getBytes(StandardCharsets.UTF_8));
    }
}
