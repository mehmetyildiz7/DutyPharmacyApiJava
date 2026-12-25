package com.mehmetyildiz.dutypharmacy.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.OptBoolean;

import java.time.LocalDate;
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
        LocalDateTime creationDate,
        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "uuuu-MM-dd", lenient = OptBoolean.FALSE) LocalDate dutyDate
) {
}
