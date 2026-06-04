package com.mehmetyildiz.dutypharmacy.scraper;

import com.mehmetyildiz.dutypharmacy.exception.ScraperApiTokensReachedLimitException;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class ScraperSession {

    private final boolean scraperApiEnabled;
    private final List<String> scraperApiTokenList;
    private int selectedScraperApiTokenIndex;

    public ScraperSession(boolean scraperApiEnabled, List<String> scraperApiTokenList) {
        this.scraperApiEnabled = scraperApiEnabled;
        this.scraperApiTokenList = new ArrayList<>(scraperApiTokenList);
    }

    public URI toRequestUri(URI targetUri) {
        if (!scraperApiEnabled) {
            return targetUri;
        }

        if (scraperApiTokenList.isEmpty()) {
            throw new IllegalStateException("ScraperAPI is enabled but no tokens were configured");
        }

        String token = scraperApiTokenList.get(selectedScraperApiTokenIndex);
        return URI.create(
                "http://api.scraperapi.com/?api_key="
                        + URLEncoder.encode(token, StandardCharsets.UTF_8)
                        + "&url="
                        + URLEncoder.encode(targetUri.toString(), StandardCharsets.UTF_8));
    }

    public boolean canRotateToken() {
        return scraperApiEnabled && selectedScraperApiTokenIndex + 1 < scraperApiTokenList.size();
    }

    public void rotateTokenOrThrow() {
        if (canRotateToken()) {
            selectedScraperApiTokenIndex++;
            return;
        }

        throw new ScraperApiTokensReachedLimitException(
                "Configured ScraperAPI token pool was exhausted for this worker");
    }
}
