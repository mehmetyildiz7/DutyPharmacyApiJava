package com.mehmetyildiz.dutypharmacy.dto;

public record NearestDutyPharmacyResponse(
        Integer provinceId,
        String name,
        String phone,
        String address,
        String districtName,
        Double latitude,
        Double longitude,
        double distance
) {
}
