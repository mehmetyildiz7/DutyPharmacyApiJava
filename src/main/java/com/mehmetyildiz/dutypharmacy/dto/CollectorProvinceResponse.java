package com.mehmetyildiz.dutypharmacy.dto;

public record CollectorProvinceResponse(
        Integer id,
        String name,
        String subdomain,
        boolean active
) {
}
