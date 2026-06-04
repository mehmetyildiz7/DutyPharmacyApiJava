package com.mehmetyildiz.dutypharmacy.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record ProvinceResponse(
        Integer id,
        String name,
        @JsonProperty("isActive") boolean active
) {
}
