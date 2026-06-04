package com.mehmetyildiz.dutypharmacy.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "collector")
public class CollectorConfigurationProperties {

    private String cron = "0 0 13 * * *";
    private String zone = "Europe/Istanbul";
    private boolean runOnStartup;
    private boolean sleepEnabled;
    private Duration sleepInterval = Duration.ofSeconds(25);
    private boolean scraperApiEnabled;
    private Duration requestTimeout = Duration.ofSeconds(30);
    private String baseUrlSuffix = ".eczaneleri.org";
    private String workersJson = "[{\"provinceStart\":1,\"provinceEnd\":81,\"scraperApiTokenList\":[],\"active\":true}]";

    public String getCron() {
        return cron;
    }

    public void setCron(String cron) {
        this.cron = cron;
    }

    public String getZone() {
        return zone;
    }

    public void setZone(String zone) {
        this.zone = zone;
    }

    public boolean isRunOnStartup() {
        return runOnStartup;
    }

    public void setRunOnStartup(boolean runOnStartup) {
        this.runOnStartup = runOnStartup;
    }

    public boolean isSleepEnabled() {
        return sleepEnabled;
    }

    public void setSleepEnabled(boolean sleepEnabled) {
        this.sleepEnabled = sleepEnabled;
    }

    public Duration getSleepInterval() {
        return sleepInterval;
    }

    public void setSleepInterval(Duration sleepInterval) {
        this.sleepInterval = sleepInterval;
    }

    public boolean isScraperApiEnabled() {
        return scraperApiEnabled;
    }

    public void setScraperApiEnabled(boolean scraperApiEnabled) {
        this.scraperApiEnabled = scraperApiEnabled;
    }

    public Duration getRequestTimeout() {
        return requestTimeout;
    }

    public void setRequestTimeout(Duration requestTimeout) {
        this.requestTimeout = requestTimeout;
    }

    public String getBaseUrlSuffix() {
        return baseUrlSuffix;
    }

    public void setBaseUrlSuffix(String baseUrlSuffix) {
        this.baseUrlSuffix = baseUrlSuffix;
    }

    public String getWorkersJson() {
        return workersJson;
    }

    public void setWorkersJson(String workersJson) {
        this.workersJson = workersJson;
    }
}
