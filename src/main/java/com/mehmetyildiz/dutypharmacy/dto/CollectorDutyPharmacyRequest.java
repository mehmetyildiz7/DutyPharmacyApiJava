package com.mehmetyildiz.dutypharmacy.dto;

import java.time.LocalDateTime;

public record CollectorDutyPharmacyRequest(
        String name,
        String phone,
        String address,
        String districtName,
        Double latitude,
        Double longitude,
        LocalDateTime creationDate
) {
}
