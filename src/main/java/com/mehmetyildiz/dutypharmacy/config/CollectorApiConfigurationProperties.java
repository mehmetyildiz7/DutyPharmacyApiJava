package com.mehmetyildiz.dutypharmacy.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "collector-api-configuration")
public class CollectorApiConfigurationProperties {

    private String authToken = "";
    private String workersJsonFile = "";
    private String workersJson = "[]";

    public String getAuthToken() {
        return authToken;
    }

    public void setAuthToken(String authToken) {
        this.authToken = authToken;
    }

    public String getWorkersJsonFile() {
        return workersJsonFile;
    }

    public void setWorkersJsonFile(String workersJsonFile) {
        this.workersJsonFile = workersJsonFile;
    }

    public String getWorkersJson() {
        return workersJson;
    }

    public void setWorkersJson(String workersJson) {
        this.workersJson = workersJson;
    }
}
