package com.mehmetyildiz.dutypharmacy.controller;

import com.mehmetyildiz.dutypharmacy.dto.DutyPharmacyResponse;
import com.mehmetyildiz.dutypharmacy.dto.NearestDutyPharmacyResponse;
import com.mehmetyildiz.dutypharmacy.dto.OutdatedPharmacyResponse;
import com.mehmetyildiz.dutypharmacy.dto.ProvinceResponse;
import com.mehmetyildiz.dutypharmacy.projection.ProvinceBorder;
import com.mehmetyildiz.dutypharmacy.service.ApiMetricsService;
import com.mehmetyildiz.dutypharmacy.service.DutyPharmacyService;
import com.mehmetyildiz.dutypharmacy.service.ProvinceService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping({"/province", "/Province"})
public class ProvinceController {

    private final ProvinceService provinceService;
    private final DutyPharmacyService dutyPharmacyService;
    private final ApiMetricsService apiMetricsService;

    private volatile List<ProvinceBorder> provinceBorders = List.of();

    public ProvinceController(ProvinceService provinceService,
                              DutyPharmacyService dutyPharmacyService,
                              ApiMetricsService apiMetricsService) {
        this.provinceService = provinceService;
        this.dutyPharmacyService = dutyPharmacyService;
        this.apiMetricsService = apiMetricsService;
    }

    @RequestMapping(
            path = {"/CheckHealth", "/checkhealth"},
            method = {RequestMethod.GET, RequestMethod.HEAD}
    )
    public ResponseEntity<Void> checkHealth() {
        return ResponseEntity.ok().build();
    }

    @GetMapping({"/GetProvinces", "/getprovinces"})
    public ResponseEntity<List<ProvinceResponse>> getProvinces() {
        try {
            List<ProvinceResponse> provinces = provinceService.getProvinces();
            apiMetricsService.recordResponseItems("getprovinces", provinces.size());
            return ResponseEntity.ok(provinces);
        } catch (Exception exception) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping({"/GetNearestDutyPharmacies", "/getnearestdutypharmacies"})
    public ResponseEntity<NearestDutyPharmacyResponse> getNearestDutyPharmacies(
            @RequestParam double latitude,
            @RequestParam double longitude) {
        try {
            NearestDutyPharmacyResponse pharmacy = dutyPharmacyService.findNearestDutyPharmacy(latitude, longitude);
            apiMetricsService.recordNearestDutyPharmacy(pharmacy.distance());
            return ResponseEntity.ok(pharmacy);
        } catch (Exception exception) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping({"/GetOutdatedPharmacies", "/getoutdatedpharmacies"})
    public ResponseEntity<List<OutdatedPharmacyResponse>> getOutdatedPharmacies(
            @RequestParam(required = false) Double latitude,
            @RequestParam(required = false) Double longitude) {
        try {
            List<OutdatedPharmacyResponse> outdatedPharmacies = dutyPharmacyService.getOutdatedPharmacies();
            long staleRecordCount = outdatedPharmacies.stream()
                    .mapToLong(OutdatedPharmacyResponse::count)
                    .sum();
            apiMetricsService.recordOutdatedResponse(outdatedPharmacies.size(), staleRecordCount);
            return ResponseEntity.ok(outdatedPharmacies);
        } catch (Exception exception) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping({"/SetDutyPharmacyBorders", "/setdutypharmacyborders"})
    public ResponseEntity<Void> setDutyPharmacyBorders() {
        try {
            provinceBorders = dutyPharmacyService.getProvinceMinMaxCoordinates();
            return ResponseEntity.ok().build();
        } catch (Exception exception) {
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping({"/GetDutyPharmacies", "/getdutypharmacies"})
    public ResponseEntity<List<DutyPharmacyResponse>> getDutyPharmacies(@RequestParam Integer provinceId) {
        try {
            List<DutyPharmacyResponse> dutyPharmacies = dutyPharmacyService.getDutyPharmacies(provinceId);
            apiMetricsService.recordResponseItems("getdutypharmacies", dutyPharmacies.size());
            return ResponseEntity.ok(dutyPharmacies);
        } catch (Exception exception) {
            return ResponseEntity.internalServerError().build();
        }
    }
}
