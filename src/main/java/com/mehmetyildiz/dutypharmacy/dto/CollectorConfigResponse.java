package com.mehmetyildiz.dutypharmacy.dto;

import com.fasterxml.jackson.databind.JsonNode;

public record CollectorConfigResponse(
        boolean enabled,
        boolean runOnStartup,
        boolean scraperApiEnabled,
        boolean sleepEnabled,
        String sleepInterval,
        JsonNode workers
) {
}
