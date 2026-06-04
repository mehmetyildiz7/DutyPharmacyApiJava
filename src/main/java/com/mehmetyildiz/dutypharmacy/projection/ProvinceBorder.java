package com.mehmetyildiz.dutypharmacy.projection;

public record ProvinceBorder(
        Integer provinceId,
        double minimumLatitude,
        double maximumLatitude,
        double minimumLongitude,
        double maximumLongitude
) {
}
