package com.mehmetyildiz.dutypharmacy;

import com.mehmetyildiz.dutypharmacy.config.CollectorApiConfigurationProperties;
import com.mehmetyildiz.dutypharmacy.config.MobileAppConfigurationProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties({
        CollectorApiConfigurationProperties.class,
        MobileAppConfigurationProperties.class
})
public class DutyPharmacyApiJavaApplication {

    public static void main(String[] args) {
        SpringApplication.run(DutyPharmacyApiJavaApplication.class, args);
    }
}
