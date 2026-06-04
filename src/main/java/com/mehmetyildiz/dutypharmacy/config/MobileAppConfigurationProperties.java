package com.mehmetyildiz.dutypharmacy.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "mobile-app-configuration")
public class MobileAppConfigurationProperties {

    private boolean interstitialAdsEnabled;
    private boolean bannerAdsEnabled = true;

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
}
