package com.mehmetyildiz.dutypharmacy.controller;

import com.mehmetyildiz.dutypharmacy.config.MobileAppConfigurationProperties;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping({"/MobileApp", "/mobileapp"})
public class MobileAppController {

    private final MobileAppConfigurationProperties configurationProperties;

    public MobileAppController(MobileAppConfigurationProperties configurationProperties) {
        this.configurationProperties = configurationProperties;
    }

    @GetMapping({"/CheckAds", "/checkads"})
    public ResponseEntity<MobileAppConfigurationProperties> checkAds() {
        return ResponseEntity.ok(configurationProperties);
    }
}
