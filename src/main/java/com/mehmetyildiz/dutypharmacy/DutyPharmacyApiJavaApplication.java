package com.mehmetyildiz.dutypharmacy;

import com.mehmetyildiz.dutypharmacy.config.MobileAppConfigurationProperties;
import com.mehmetyildiz.dutypharmacy.config.CollectorConfigurationProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@EnableConfigurationProperties({
        MobileAppConfigurationProperties.class,
        CollectorConfigurationProperties.class
})
public class DutyPharmacyApiJavaApplication {

    public static void main(String[] args) {
        SpringApplication.run(DutyPharmacyApiJavaApplication.class, args);
    }
}
