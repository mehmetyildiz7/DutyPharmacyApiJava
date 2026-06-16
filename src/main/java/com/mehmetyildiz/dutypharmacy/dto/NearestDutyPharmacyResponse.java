package com.mehmetyildiz.dutypharmacy.dto;

import java.time.LocalDateTime;

public record NearestDutyPharmacyResponse(
        Integer provinceId,
        String name,
        String phone,
        String address,
        String districtName,
        Double latitude,
        Double longitude,
        double distance,
        LocalDateTime creationDate
) {
}
