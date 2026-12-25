package com.mehmetyildiz.dutypharmacy.controller;

import com.mehmetyildiz.dutypharmacy.dto.CollectorDutyPharmacyReplaceRequest;
import com.mehmetyildiz.dutypharmacy.dto.CollectorDutyPharmacyRequest;
import com.mehmetyildiz.dutypharmacy.dto.CollectorProvinceResponse;
import com.mehmetyildiz.dutypharmacy.entity.DutyPharmacy;
import com.mehmetyildiz.dutypharmacy.entity.Province;
import com.mehmetyildiz.dutypharmacy.service.ApiMetricsService;
import com.mehmetyildiz.dutypharmacy.service.CollectorApiAuthorizationService;
import com.mehmetyildiz.dutypharmacy.service.DutyPharmacyService;
import com.mehmetyildiz.dutypharmacy.service.ProvinceService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping({"/Collector", "/collector"})
public class CollectorDataController {

    private final CollectorApiAuthorizationService authorizationService;
    private final ProvinceService provinceService;
    private final DutyPharmacyService dutyPharmacyService;
    private final ApiMetricsService apiMetricsService;

    public CollectorDataController(
            CollectorApiAuthorizationService authorizationService,
            ProvinceService provinceService,
            DutyPharmacyService dutyPharmacyService,
            ApiMetricsService apiMetricsService) {
        this.authorizationService = authorizationService;
        this.provinceService = provinceService;
        this.dutyPharmacyService = dutyPharmacyService;
        this.apiMetricsService = apiMetricsService;
    }

    @GetMapping({"/Provinces", "/provinces"})
    public ResponseEntity<List<CollectorProvinceResponse>> provinces(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestHeader(value = "X-Collector-Config-Token", required = false) String legacyToken,
            @RequestParam int provinceStart,
            @RequestParam int provinceEnd) {
        if (!authorizationService.isAuthorized(authorization, legacyToken)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        List<CollectorProvinceResponse> provinces = provinceService.findActiveProvincesInRange(provinceStart, provinceEnd)
                .stream()
                .map(this::toResponse)
                .toList();
        apiMetricsService.recordResponseItems("collector_provinces", provinces.size());
        return ResponseEntity.ok(provinces);
    }

    @PostMapping({"/DutyPharmacies/Replace", "/duty-pharmacies/replace"})
    public ResponseEntity<Void> replaceDutyPharmacies(
            @RequestHeader(value = "Authorization", required = false) String authorization,
            @RequestHeader(value = "X-Collector-Config-Token", required = false) String legacyToken,
            @RequestBody CollectorDutyPharmacyReplaceRequest request) {
        if (!authorizationService.isAuthorized(authorization, legacyToken)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        if (request == null || request.provinceId() == null || request.dutyPharmacies() == null) {
            return ResponseEntity.badRequest().build();
        }

        List<DutyPharmacy> dutyPharmacies = request.dutyPharmacies().stream()
                .map(pharmacy -> toEntity(request.provinceId(), pharmacy))
                .toList();
        dutyPharmacyService.replaceRange(request.provinceId(), dutyPharmacies);
        apiMetricsService.recordCollectorReplace(request.provinceId(), dutyPharmacies.size());
        return ResponseEntity.noContent().build();
    }

    private CollectorProvinceResponse toResponse(Province province) {
        return new CollectorProvinceResponse(
                province.getId(),
                province.getName(),
                province.getSubdomain(),
                province.isActive());
    }

    private DutyPharmacy toEntity(Integer provinceId, CollectorDutyPharmacyRequest request) {
        DutyPharmacy dutyPharmacy = new DutyPharmacy();
        dutyPharmacy.setProvinceId(provinceId);
        dutyPharmacy.setName(request.name());
        dutyPharmacy.setPhone(request.phone());
        dutyPharmacy.setAddress(request.address());
        dutyPharmacy.setDistrictName(request.districtName());
        dutyPharmacy.setLatitude(request.latitude());
        dutyPharmacy.setLongitude(request.longitude());
        dutyPharmacy.setCreationDate(
                request.creationDate() == null ? LocalDateTime.now() : request.creationDate());
        dutyPharmacy.setDutyDate(request.dutyDate());
        return dutyPharmacy;
    }
}
