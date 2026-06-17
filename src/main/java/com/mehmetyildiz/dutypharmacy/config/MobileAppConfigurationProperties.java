package com.mehmetyildiz.dutypharmacy.config;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "mobile-app-configuration")
public class MobileAppConfigurationProperties {

    private boolean interstitialAdsEnabled;
    private boolean bannerAdsEnabled = true;
    private boolean collectorEnabled = true;
    private boolean collectorRunOnStartup;
    private boolean collectorScraperApiEnabled;
    private boolean collectorSleepEnabled;
    private java.time.Duration collectorSleepInterval = java.time.Duration.ofSeconds(25);
    private List<String> adminAllowedCredentialIds;
    private String adminAllowedOrigins;
    private boolean adminDeviceBindingStrict = true;

    public boolean isInterstitialAdsEnabled() {
        return interstitialAdsEnabled;
    }

    public void setInterstitialAdsEnabled(boolean interstitialAdsEnabled) {
        this.interstitialAdsEnabled = interstitialAdsEnabled;
    }

    public boolean isBannerAdsEnabled() {
        return bannerAdsEnabled;
    }

    public void setBannerAdsEnabled(boolean bannerAdsEnabled) {
        this.bannerAdsEnabled = bannerAdsEnabled;
    }

    public boolean isCollectorEnabled() {
        return collectorEnabled;
    }

    public void setCollectorEnabled(boolean collectorEnabled) {
        this.collectorEnabled = collectorEnabled;
    }

    public boolean isCollectorRunOnStartup() {
        return collectorRunOnStartup;
    }

    public void setCollectorRunOnStartup(boolean collectorRunOnStartup) {
        this.collectorRunOnStartup = collectorRunOnStartup;
    }

    public boolean isCollectorScraperApiEnabled() {
        return collectorScraperApiEnabled;
    }

    public void setCollectorScraperApiEnabled(boolean collectorScraperApiEnabled) {
        this.collectorScraperApiEnabled = collectorScraperApiEnabled;
    }

    public boolean isCollectorSleepEnabled() {
        return collectorSleepEnabled;
    }

    public void setCollectorSleepEnabled(boolean collectorSleepEnabled) {
        this.collectorSleepEnabled = collectorSleepEnabled;
    }

    public java.time.Duration getCollectorSleepInterval() {
        return collectorSleepInterval;
    }

    public void setCollectorSleepInterval(java.time.Duration collectorSleepInterval) {
        this.collectorSleepInterval = collectorSleepInterval;
    }

    public List<String> getAdminAllowedCredentialIds() {
        return adminAllowedCredentialIds;
    }

    public void setAdminAllowedCredentialIds(List<String> adminAllowedCredentialIds) {
        this.adminAllowedCredentialIds = adminAllowedCredentialIds;
    }

    public String getAdminAllowedOrigins() {
        return adminAllowedOrigins;
    }

    public void setAdminAllowedOrigins(String adminAllowedOrigins) {
        this.adminAllowedOrigins = adminAllowedOrigins;
    }

    public boolean isAdminDeviceBindingStrict() {
        return adminDeviceBindingStrict;
    }

    public void setAdminDeviceBindingStrict(boolean adminDeviceBindingStrict) {
        this.adminDeviceBindingStrict = adminDeviceBindingStrict;
    }
}
