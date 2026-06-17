package com.mehmetyildiz.dutypharmacy.dto;

import java.util.List;

public record CollectorDutyPharmacyReplaceRequest(
        Integer provinceId,
        List<CollectorDutyPharmacyRequest> dutyPharmacies
) {
}
