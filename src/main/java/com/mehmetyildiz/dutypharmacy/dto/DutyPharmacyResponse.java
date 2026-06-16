package com.mehmetyildiz.dutypharmacy.dto;

import java.time.LocalDateTime;

public record DutyPharmacyResponse(
        String name,
        String phone,
        String address,
        String districtName,
        String provinceName,
        Double latitude,
        Double longitude,
        LocalDateTime creationDate
) {
}
